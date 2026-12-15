package ma.wcupatlas.modules.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import ma.wcupatlas.config.LocaleConfig;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.auth.service.AuthService;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.GlobalExceptionHandler;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, LocaleConfig.class, ma.wcupatlas.shared.localization.ApiLanguageResolver.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private CookieCsrfTokenRepository csrfTokenRepository;

    @Test
    void registerReturnsCreatedUser() throws Exception {
        when(authService.register(any(), any())).thenReturn(
            new RegisterResponse(UUID.randomUUID(), "alice@example.com", "Alice"));

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!","displayName":"Alice","termsAccepted":true}
                    """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    void registerRejectsInvalidEmailWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"not-an-email","password":"StrongPass123!","displayName":"Alice","termsAccepted":true}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("INVALID_EMAIL"))
            .andExpect(jsonPath("$.fieldErrors.email").exists());
    }

    @Test
    void registerRejectsDisplayNamesOutsideThreeToFiftyCharacters() throws Exception {
        for (String displayName : java.util.List.of("ab", " a ", "A".repeat(51))) {
            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(APPLICATION_JSON)
                    .content(registrationBody(displayName)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.displayName").exists());
        }
    }

    @Test
    void registerAcceptsDisplayNamesAtThreeAndFiftyCharacterBoundaries() throws Exception {
        when(authService.register(any(), any())).thenReturn(
            new RegisterResponse(UUID.randomUUID(), "alice@example.com", "Alice"));

        for (String displayName : java.util.List.of("abc", " abc ", "A".repeat(50))) {
            mockMvc.perform(post("/api/v1/auth/register")
                    .contentType(APPLICATION_JSON)
                    .content(registrationBody(displayName)))
                .andExpect(status().isCreated());
        }
    }

    @Test
    void registerLocalizesValidationErrorsInFrench() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .header("Accept-Language", "fr")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"","password":"StrongPass123!","displayName":"Alice","termsAccepted":true}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("MISSING_FIELDS"))
            .andExpect(jsonPath("$.message").value("L'adresse e-mail est requise."))
            .andExpect(jsonPath("$.fieldErrors.email").value("L'adresse e-mail est requise."));
    }

    @Test
    void registerRejectsWhenTermsAreNotAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!","displayName":"Alice","termsAccepted":false}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("TERMS_NOT_ACCEPTED"))
            .andExpect(jsonPath("$.fieldErrors.termsAccepted").value("You must accept the terms"));
    }

    private static UserPrincipal pendingUser() {
        return new UserPrincipal(UUID.randomUUID(), "alice@example.com", "hash", java.util.List.of());
    }

    private String registrationBody(String displayName) {
        return """
            {"email":"alice@example.com","password":"StrongPass123!","displayName":"%s","termsAccepted":true}
            """.formatted(displayName);
    }

    @Test
    void successfulLoginReturnsNoTokensAndCreatesAuthenticatedSession() throws Exception {
        UserPrincipal principal = new UserPrincipal(
            UUID.randomUUID(), "alice@example.com", "hash", java.util.List.of());
        when(authService.login(any(), any())).thenReturn(new AuthService.LoginResult(
            UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()), null));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist())
            .andExpect(jsonPath("$.twoFactorRequired").doesNotExist());
    }

    @Test
    void googleLoginCreatesSessionWithUserAuthoritiesAndSameResponseShape() throws Exception {
        UserPrincipal principal = new UserPrincipal(
            UUID.randomUUID(),
            "alice@example.com",
            "",
            java.util.List.of(new SimpleGrantedAuthority("ROLE_USER")));
        when(authService.googleLogin(any())).thenReturn(new AuthService.LoginResult(
            UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities()), null));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/google")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"idToken":"google-id-token"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist())
            .andExpect(jsonPath("$.twoFactorRequired").doesNotExist())
            .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        SecurityContext context = (SecurityContext) session.getAttribute(
            org.springframework.security.web.context.HttpSessionSecurityContextRepository
                .SPRING_SECURITY_CONTEXT_KEY);
        assertThat(context.getAuthentication().getPrincipal()).isEqualTo(principal);
        assertThat(context.getAuthentication().getAuthorities())
            .extracting("authority")
            .containsExactly("ROLE_USER");
    }

    @Test
    void googleLoginReturnsSameTwoFactorChallengeAsPasswordLogin() throws Exception {
        when(authService.googleLogin(any())).thenReturn(
            new AuthService.LoginResult(null, pendingUser()));

        MvcResult result = mockMvc.perform(post("/api/v1/auth/google")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"idToken":"google-id-token"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.twoFactorRequired").value(true))
            .andExpect(jsonPath("$.twoFactorToken").doesNotExist())
            .andReturn();

        assertThat(result.getRequest().getSession(false)).isNotNull();
    }

    @Test
    void loginReturnsTwoFactorChallengeWithoutPendingToken() throws Exception {
        when(authService.login(any(), any())).thenReturn(new AuthService.LoginResult(null, pendingUser()));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.twoFactorRequired").value(true))
            .andExpect(jsonPath("$.twoFactorToken").doesNotExist());
    }

    @Test
    void wrongCredentialsReturnsStandardUnauthorizedError() throws Exception {
        when(authService.login(any(), any())).thenThrow(
            new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "Invalid credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"wrong-password"}
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void registerReturnsEmailAlreadyExistsCode() throws Exception {
        when(authService.register(any(), any())).thenThrow(
            new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS, "Email already registered"));

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!","displayName":"Alice","termsAccepted":true}
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_EXISTS"));
    }

    @Test
    void logoutInvalidatesSessionAndExpiresSessionCookie() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/v1/auth/logout").session(session))
            .andExpect(status().isNoContent())
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.containsString("JSESSIONID=;")))
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.containsString("Max-Age=0")))
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.containsString("HttpOnly")))
            .andExpect(header().string("Set-Cookie",
                org.hamcrest.Matchers.containsString("SameSite=lax")));

        org.assertj.core.api.Assertions.assertThat(session.isInvalid()).isTrue();
    }
}
