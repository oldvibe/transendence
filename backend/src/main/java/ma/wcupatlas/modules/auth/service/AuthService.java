package ma.wcupatlas.modules.auth.service;

import java.util.Locale;
import java.util.UUID;
import java.time.Instant;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.RefreshTokenRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TokenResponse;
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
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        RefreshTokenRepository refreshTokenRepository
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim();
        if (normalizedEmail.isBlank()) {
            throw new BusinessException(LocalizedMessage.of("error.validation.notBlank", "email"));
        }
        if (request.password() == null || request.password().length() < 8) {
            throw new BusinessException(LocalizedMessage.of("error.validation.passwordSize"));
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException(LocalizedMessage.of("error.conflict.emailRegistered", normalizedEmail));
        }

        Role userRole = roleRepository.findByName("USER")
            .orElseGet(() -> roleRepository.save(new Role("USER")));

        User user = new User();
        user.setEmail(normalizedEmail.toLowerCase(Locale.ROOT));
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.getRoles().add(userRole);

        User saved = userRepository.save(user);
        return new RegisterResponse(saved.getId(), saved.getEmail(), saved.getDisplayName());
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = userRepository.findById(principal.userId())
            .orElseThrow(() -> new ResourceNotFoundException("User", principal.userId()));

        return createTokenResponse(user);
    }

    @Transactional
    public TokenResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        if (!jwtService.validateToken(refreshToken) || !"REFRESH".equals(jwtService.extractTokenType(refreshToken))) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }

        UUID tokenId = parseTokenId(refreshToken);
        UUID userId = parseUserId(refreshToken);
        Instant now = Instant.now();
        if (refreshTokenRepository.revokeIfActive(tokenId, now) != 1) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        return createTokenResponse(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        if (!jwtService.validateToken(refreshToken) || !"REFRESH".equals(jwtService.extractTokenType(refreshToken))) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }
        if (refreshTokenRepository.revokeIfActive(parseTokenId(refreshToken), Instant.now()) != 1) {
            throw new InvalidTokenException("Invalid or expired refresh token");
        }
    }

    private TokenResponse createTokenResponse(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = jwtService.generateRefreshToken(user);
        UUID tokenId = parseTokenId(refreshToken);
        refreshTokenRepository.save(new RefreshToken(tokenId, user.getId(), jwtService.extractExpiration(refreshToken)));
        return new TokenResponse(accessToken, refreshToken, jwtService.getAccessTokenValiditySeconds());
    }

    private UUID parseTokenId(String token) {
        try {
            return UUID.fromString(jwtService.extractTokenId(token));
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidTokenException("Invalid refresh token");
        }
    }

    private UUID parseUserId(String token) {
        try {
            return jwtService.extractUserId(token);
        } catch (IllegalArgumentException | NullPointerException exception) {
            throw new InvalidTokenException("Invalid refresh token");
        }
    }
}
