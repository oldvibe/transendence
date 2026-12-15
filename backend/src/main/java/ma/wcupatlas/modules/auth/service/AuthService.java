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
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jwt.Jwt;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final TwoFactorService twoFactorService;
    private final GoogleIdentityService googleIdentityService;
    private final TermsService termsService;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        TwoFactorService twoFactorService,
        GoogleIdentityService googleIdentityService,
        TermsService termsService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.twoFactorService = twoFactorService;
        this.googleIdentityService = googleIdentityService;
        this.termsService = termsService;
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

    @Transactional
    public LoginResult login(LoginRequest request) {
        User existing = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        if (existing == null) {
            throw new UnauthorizedException(ErrorCode.USER_NOT_FOUND,
                "No account found with this email.");
        }
        if (!existing.isEnabled()) {
            throw new UnauthorizedException(ErrorCode.ACCOUNT_DISABLED,
                LocalizedMessage.of("error.auth.accountDisabled"));
        }
        if (existing.getPasswordHash() == null) {
            throw new UnauthorizedException(ErrorCode.USE_GOOGLE_LOGIN,
                "This account uses Google sign-in. Please use 'Continue with Google'.");
        }
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim(), request.password())
            );
        } catch (BadCredentialsException exception) {
            throw new UnauthorizedException(ErrorCode.WRONG_PASSWORD,
                "Incorrect password. Try again or reset it.");
        }
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.userId())
            .orElseThrow(() -> new ResourceNotFoundException("User", principal.userId()));
        return user.isTwoFactorEnabled()
            ? LoginResult.twoFactor(principal)
            : LoginResult.authenticated(authentication);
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
                existing.setGoogleId(googleId);
                return userRepository.save(existing);
            }
            Role userRole = roleRepository.findByName("USER")
                .orElseGet(() -> roleRepository.save(new Role("USER")));
            User created = new User();
            created.setEmail(email);
            created.setDisplayName(google.getClaimAsString("name") == null
                ? email.substring(0, email.indexOf('@')) : google.getClaimAsString("name"));
            created.setImage(google.getClaimAsString("picture"));
            created.setGoogleId(googleId);
            created.getRoles().add(userRole);
            return userRepository.save(created);
        });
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
