package ma.wcupatlas.modules.auth.service;

import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.GoogleLoginRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorDisableRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorEnableResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorSetupResponse;
import ma.wcupatlas.modules.auth.security.PasswordRules;
import ma.wcupatlas.modules.auth.security.SignInsEndedEvent;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class AuthService {

    /** Length of the display_name column. */
    private static final int MAX_DISPLAY_NAME = 120;

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final TwoFactorService twoFactorService;
    private final GoogleIdentityService googleIdentityService;
    private final TermsService termsService;
    private final LoginAttemptLimiter loginAttempts;
    private final ApplicationEventPublisher events;
    /** Compared against when there is no password to check, to take the same time. */
    private final String unusedPasswordHash;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        TwoFactorService twoFactorService,
        GoogleIdentityService googleIdentityService,
        TermsService termsService,
        LoginAttemptLimiter loginAttempts,
        ApplicationEventPublisher events
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.twoFactorService = twoFactorService;
        this.googleIdentityService = googleIdentityService;
        this.termsService = termsService;
        this.loginAttempts = loginAttempts;
        this.events = events;
        this.unusedPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request, String ipAddress) {
        String normalizedEmail = request.email().trim();
        if (normalizedEmail.isBlank()) {
            throw new BusinessException(ErrorCode.MISSING_FIELDS, "Email is required.");
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_SHORT, "Password must be at least 8 characters.");
        }
        PasswordRules.requireHashable(request.password());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS,
                LocalizedMessage.of("ERROR_EMAIL_REGISTERED", normalizedEmail));
        }

        Role userRole = roleRepository.findByName("USER")
            .orElseGet(() -> roleRepository.save(new Role("USER")));

        User user = new User();
        user.setEmail(normalizedEmail.toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.getRoles().add(userRole);

        User saved = userRepository.save(user);
        termsService.recordAcceptance(saved.getId(), ipAddress);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getDisplayName());
    }

    /**
     * Every refused login gets the same answer and checks exactly one password hash, so neither
     * the reply nor its duration tells which emails have an account.
     */
    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request, String ipAddress) {
        loginAttempts.begin(request.email(), ipAddress);
        User user = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        boolean hasPassword = user != null && user.getPasswordHash() != null;
        boolean matches = passwordEncoder.matches(
            request.password(), hasPassword ? user.getPasswordHash() : unusedPasswordHash);
        if (!hasPassword || !matches) {
            throw new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS,
                LocalizedMessage.of("error.auth.invalidCredentials"));
        }
        loginAttempts.succeeded(request.email(), ipAddress);
        return signIn(user);
    }

    @Transactional
    public LoginResult googleLogin(GoogleLoginRequest request) {
        Jwt google = googleIdentityService.verify(request.idToken());
        String googleId = google.getSubject();
        String email = google.getClaimAsString("email").trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByGoogleId(googleId).orElseGet(() -> {
            User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (existing != null) {
                if (existing.getGoogleId() != null && !existing.getGoogleId().equals(googleId)) {
                    throw new BusinessException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        LocalizedMessage.of("error.auth.googleInvalid"));
                }
                // Google proves who owns this email; registering with it did not. The password may
                // belong to someone else, so it stops working, and so do the sessions it opened.
                existing.setPasswordHash(null);
                existing.setGoogleId(googleId);
                events.publishEvent(new SignInsEndedEvent(existing.getId()));
                return userRepository.save(existing);
            }
            Role userRole = roleRepository.findByName("USER")
                .orElseGet(() -> roleRepository.save(new Role("USER")));
            User created = new User();
            created.setEmail(email);
            String name = google.getClaimAsString("name") == null
                ? email.substring(0, email.indexOf('@')) : google.getClaimAsString("name");
            created.setDisplayName(name.codePointCount(0, name.length()) <= MAX_DISPLAY_NAME
                ? name : name.substring(0, name.offsetByCodePoints(0, MAX_DISPLAY_NAME)));
            created.setImage(google.getClaimAsString("picture"));
            created.setGoogleId(googleId);
            created.getRoles().add(userRole);
            return userRepository.save(created);
        });
        return signIn(user);
    }

    /** The last step of every login, once the password or the Google token was accepted. */
    private static LoginResult signIn(User user) {
        if (!user.isEnabled()) {
            throw new UnauthorizedException(ErrorCode.ACCOUNT_DISABLED,
                LocalizedMessage.of("error.auth.accountDisabled"));
        }
        UserPrincipal principal = UserPrincipal.from(user);
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            principal, null, principal.getAuthorities());
        return user.isTwoFactorEnabled()
            ? LoginResult.twoFactor(principal)
            : LoginResult.authenticated(authentication);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public Authentication verifyTwoFactor(UserPrincipal pending, String code) {
        // Lock on the first read: an unlocked read would stay cached in this transaction, and
        // parallel requests would then all check their code against the same old attempt count.
        User user = userRepository.findByIdForUpdate(pending.userId())
            .orElseThrow(() -> new UnauthorizedException(ErrorCode.AUTH_REQUIRED, "Please sign in again."));
        if (!user.isEnabled()) {
            throw new UnauthorizedException(ErrorCode.ACCOUNT_DISABLED,
                LocalizedMessage.of("error.auth.accountDisabled"));
        }
        // The password step of this login no longer counts if the password changed since.
        if (!user.isTwoFactorEnabled() || !pending.hasCurrentPassword(user)) {
            throw new UnauthorizedException(ErrorCode.AUTH_REQUIRED, "Please sign in again.");
        }
        twoFactorService.verifyLoginCode(user.getId(), code);
        UserPrincipal principal = UserPrincipal.from(user);
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities());
    }

    @Transactional
    public TwoFactorSetupResponse setupTwoFactor(UUID userId) {
        return twoFactorService.setup(userId);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TwoFactorEnableResponse enableTwoFactor(UUID userId, String code) {
        return twoFactorService.enable(userId, code);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void disableTwoFactor(UUID userId, TwoFactorDisableRequest request) {
        twoFactorService.disable(userId, request.currentPassword(), request.code());
    }

    public record LoginResult(Authentication authentication, UserPrincipal twoFactorUser) {
        static LoginResult authenticated(Authentication authentication) {
            return new LoginResult(authentication, null);
        }

        static LoginResult twoFactor(UserPrincipal user) {
            return new LoginResult(null, user);
        }
    }
}
