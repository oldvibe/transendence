package ma.wcupatlas.modules.auth.service;

import java.util.Locale;
import java.util.UUID;
import java.time.Instant;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.AuthResponse;
import ma.wcupatlas.modules.auth.dto.GoogleLoginRequest;
import ma.wcupatlas.modules.auth.dto.RefreshTokenRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TokenResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorDisableRequest;
import ma.wcupatlas.modules.auth.dto.TwoFactorEnableResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorSetupResponse;
import ma.wcupatlas.modules.auth.entity.RefreshToken;
import ma.wcupatlas.modules.auth.repository.RefreshTokenRepository;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.InvalidTokenException;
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
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TwoFactorService twoFactorService;
    private final GoogleIdentityService googleIdentityService;
    private final TermsService termsService;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        RefreshTokenRepository refreshTokenRepository,
        TwoFactorService twoFactorService,
        GoogleIdentityService googleIdentityService,
        TermsService termsService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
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
    public AuthResponse login(LoginRequest request) {
        User existing = userRepository.findByEmailIgnoreCase(request.email().trim()).orElse(null);
        if (existing == null) {
            throw new UnauthorizedException(ErrorCode.USER_NOT_FOUND,
                "No account found with this email.");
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

        return authenticationResponse(user);
    }

    @Transactional
    public AuthResponse googleLogin(GoogleLoginRequest request) {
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
        return authenticationResponse(user);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthResponse verifyTwoFactor(String twoFactorToken, String code) {
        if (!jwtService.validateToken(twoFactorToken)
            || !"2FA_PENDING".equals(jwtService.extractTokenType(twoFactorToken))) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }
        UUID userId = parseUserId(twoFactorToken);
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED"));
        if (!user.isTwoFactorEnabled()) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }
        twoFactorService.verifyLoginCode(userId, code);
        return AuthResponse.tokens(createTokenResponse(user));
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

    @Transactional
    public TokenResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        if (!jwtService.validateToken(refreshToken) || !"REFRESH".equals(jwtService.extractTokenType(refreshToken))) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }

        UUID tokenId = parseTokenId(refreshToken);
        UUID userId = parseUserId(refreshToken);
        Instant now = Instant.now();
        if (refreshTokenRepository.revokeIfActive(tokenId, now) != 1) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        return createTokenResponse(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        if (!jwtService.validateToken(refreshToken) || !"REFRESH".equals(jwtService.extractTokenType(refreshToken))) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }
        if (refreshTokenRepository.revokeIfActive(parseTokenId(refreshToken), Instant.now()) != 1) {
            throw new InvalidTokenException(ErrorCode.TOKEN_EXPIRED, "ERROR_INVALID_OR_EXPIRED");
        }
    }

    private TokenResponse createTokenResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        UUID tokenId = parseTokenId(refreshToken);
        refreshTokenRepository.save(new RefreshToken(tokenId, user.getId(), jwtService.extractExpiration(refreshToken)));
        return new TokenResponse(accessToken, refreshToken, jwtService.getAccessTokenValiditySeconds());
    }

    private AuthResponse authenticationResponse(User user) {
        return user.isTwoFactorEnabled()
            ? AuthResponse.twoFactor(jwtService.generateTwoFactorToken(user))
            : AuthResponse.tokens(createTokenResponse(user));
    }

    private UUID parseTokenId(String token) {
        try {
            return UUID.fromString(jwtService.extractTokenId(token));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidTokenException(ErrorCode.INVALID_TOKEN, "ERROR_INVALID_TOKEN");
        }
    }

    private UUID parseUserId(String token) {
        try {
            return jwtService.extractUserId(token);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidTokenException(ErrorCode.INVALID_TOKEN, "ERROR_INVALID_TOKEN");
        }
    }
}
