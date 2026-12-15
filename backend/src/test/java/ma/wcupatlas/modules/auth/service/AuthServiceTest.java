package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.auth.dto.GoogleLoginRequest;
import ma.wcupatlas.modules.auth.dto.LoginRequest;
import ma.wcupatlas.modules.auth.dto.RegisterRequest;
import ma.wcupatlas.modules.auth.repository.TermsAcceptanceRepository;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock private UserRepository userRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private TwoFactorService twoFactorService;
    @Mock private GoogleIdentityService googleIdentityService;
    @Mock private TermsService termsService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
            userRepository, roleRepository, passwordEncoder, authenticationManager,
            twoFactorService, googleIdentityService, termsService);
    }

    @Test
    void registerNormalizesEmailHashesPasswordAndUsesSeededRole() {
        Role userRole = new Role("USER");
        when(userRepository.existsByEmailIgnoreCase("ALICE@example.com")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("StrongPass123!")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", USER_ID);
            return saved;
        });

        var response = authService.register(
            new RegisterRequest("ALICE@example.com", "StrongPass123!", " Alice ", true), "198.51.100.10");

        assertThat(response.id()).isEqualTo(USER_ID);
        assertThat(response.email()).isEqualTo("alice@example.com");
        assertThat(response.displayName()).isEqualTo("Alice");
        ArgumentCaptor<User> savedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertThat(savedUser.getValue().getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(savedUser.getValue().getRoles()).containsExactly(userRole);
        verify(termsService).recordAcceptance(USER_ID, "198.51.100.10");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
            new RegisterRequest("alice@example.com", "StrongPass123!", "Alice", true), "198.51.100.10"))
            .isInstanceOf(ConflictException.class)
            .extracting("code")
            .isEqualTo(ErrorCode.EMAIL_ALREADY_EXISTS);
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerRejectsBlankEmailAndShortPassword() {
        assertThatThrownBy(() -> authService.register(
            new RegisterRequest("   ", "StrongPass123!", "Alice", true), "198.51.100.10"))
            .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> authService.register(
            new RegisterRequest("alice@example.com", "short", "Alice", true), "198.51.100.10"))
            .isInstanceOf(BusinessException.class);
        verify(userRepository, never()).existsByEmailIgnoreCase(any());
    }

    @Test
    void loginReturnsAuthenticationForSessionCreation() {
        User user = userWithId();
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            UserPrincipal.from(user), null, UserPrincipal.from(user).getAuthorities());
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        var result = authService.login(new LoginRequest("alice@example.com", "StrongPass123!"));

        assertThat(result.authentication()).isSameAs(authentication);
        assertThat(result.twoFactorUser()).isNull();
    }

    @Test
    void loginWithTwoFactorReturnsPendingUserId() {
        User user = userWithId();
        user.setTwoFactorEnabled(true);
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
            UserPrincipal.from(user), null, UserPrincipal.from(user).getAuthorities());
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        var result = authService.login(new LoginRequest("alice@example.com", "StrongPass123!"));

        assertThat(result.authentication()).isNull();
        assertThat(result.twoFactorUser().userId()).isEqualTo(USER_ID);
    }

    @Test
    void googleLoginCreatesPasswordlessUserAndReturnsAuthentication() {
        Role userRole = new Role("USER");
        Jwt googleProfile = Jwt.withTokenValue("id-token")
            .header("alg", "RS256")
            .subject("google-subject")
            .claim("email", "Alice@Example.com")
            .claim("email_verified", true)
            .claim("name", "Alice")
            .claim("picture", "https://example.com/alice.png")
            .issuedAt(OffsetDateTime.now().toInstant())
            .expiresAt(OffsetDateTime.now().plusMinutes(5).toInstant())
            .build();
        when(googleIdentityService.verify("id-token")).thenReturn(googleProfile);
        when(userRepository.findByGoogleId("google-subject")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", USER_ID);
            return saved;
        });

        var result = authService.googleLogin(new GoogleLoginRequest("id-token"));

        assertThat(result.authentication().getPrincipal()).isInstanceOf(UserPrincipal.class);
        assertThat(result.authentication().getAuthorities())
            .extracting("authority")
            .containsExactly("ROLE_USER");
        assertThat(result.twoFactorUser()).isNull();
        ArgumentCaptor<User> createdUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(createdUser.capture());
        assertThat(createdUser.getValue().getEmail()).isEqualTo("alice@example.com");
        assertThat(createdUser.getValue().getGoogleId()).isEqualTo("google-subject");
        assertThat(createdUser.getValue().getPasswordHash()).isNull();
        assertThat(createdUser.getValue().getDisplayName()).isEqualTo("Alice");
        assertThat(createdUser.getValue().getImage()).isEqualTo("https://example.com/alice.png");
        assertThat(createdUser.getValue().getRoles()).containsExactly(userRole);
    }

    @Test
    void loginPropagatesInvalidCredentials() {
        User user = userWithId();
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class)))
            .thenThrow(new BadCredentialsException("Invalid credentials"));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alice@example.com", "wrong-password")))
            .isInstanceOf(UnauthorizedException.class)
            .extracting("code")
            .isEqualTo(ErrorCode.WRONG_PASSWORD);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void twoFactorVerificationReturnsAuthenticatedPrincipal() {
        User user = userWithId();
        user.setTwoFactorEnabled(true);
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));

        Authentication result = authService.verifyTwoFactor(UserPrincipal.from(user), "123456");

        verify(twoFactorService).verifyLoginCode(USER_ID, "123456");
        assertThat(result.getPrincipal()).isEqualTo(UserPrincipal.from(user));
    }

    @Test
    void principalMapsSeededRoleNamesToSpringAuthorities() {
        User user = userWithId();
        user.getRoles().add(new Role("ADMIN"));

        assertThat(UserPrincipal.from(user).getAuthorities())
            .extracting("authority")
            .contains("ROLE_USER", "ROLE_ADMIN");
    }

    private User userWithId() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", USER_ID);
        user.setEmail("alice@example.com");
        user.setPasswordHash("bcrypt-hash");
        user.setDisplayName("Alice");
        user.getRoles().add(new Role("USER"));
        return user;
    }
}
