package ma.wcupatlas.modules.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import ma.wcupatlas.config.LocaleConfig;
import ma.wcupatlas.modules.auth.dto.AuthResponse;
import ma.wcupatlas.modules.auth.dto.RegisterResponse;
import ma.wcupatlas.modules.auth.dto.TokenResponse;
import ma.wcupatlas.modules.auth.service.AuthService;
import ma.wcupatlas.shared.exception.GlobalExceptionHandler;
import ma.wcupatlas.shared.exception.InvalidTokenException;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class, LocaleConfig.class, ma.wcupatlas.shared.localization.ApiLanguageResolver.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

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
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.fieldErrors.email").exists());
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
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.fieldErrors.termsAccepted").value("You must accept the terms"));
    }

    @Test
    void loginReturnsTokens() throws Exception {
        when(authService.login(any())).thenReturn(AuthResponse.tokens(new TokenResponse("access", "refresh", 900)));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").value("access"))
            .andExpect(jsonPath("$.twoFactorRequired").doesNotExist())
            .andExpect(jsonPath("$.expiresIn").value(900));
    }

    @Test
    void loginReturnsTwoFactorChallengeWithoutTokens() throws Exception {
        when(authService.login(any())).thenReturn(AuthResponse.twoFactor("pending-token"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"StrongPass123!"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.twoFactorRequired").value(true))
            .andExpect(jsonPath("$.twoFactorToken").value("pending-token"))
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void loginReturnsStandardUnauthorizedError() throws Exception {
        when(authService.login(any())).thenThrow(new UnauthorizedException("Invalid credentials"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content("""
                    {"email":"alice@example.com","password":"wrong-password"}
                    """))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

            @Test
            void refreshReturnsRotatedTokens() throws Exception {
            when(authService.refresh(any())).thenReturn(new TokenResponse("new-access", "new-refresh", 900));

            mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\"old-refresh\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("new-access"))
                .andExpect(jsonPath("$.refreshToken").value("new-refresh"));
            }

            @Test
            void refreshRejectsBlankTokenWithFieldErrors() throws Exception {
            mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.refreshToken").exists());
            }

            @Test
            void refreshReturnsSpecificInvalidTokenError() throws Exception {
                when(authService.refresh(any())).thenThrow(new InvalidTokenException("ERROR_INVALID_OR_EXPIRED"));

                mockMvc.perform(post("/api/v1/auth/refresh")
                    .header("Accept-Language", "ar")
                    .contentType(APPLICATION_JSON)
                    .content("{\"refreshToken\":\"expired-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"))
                .andExpect(jsonPath("$.message").value("انتهت جلستك. يرجى تسجيل الدخول مرة أخرى."));
            }

    @Test
    void logoutReturnsNoContent() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                .contentType(APPLICATION_JSON)
            .content("{\"refreshToken\":\"valid-token\"}"))
            .andExpect(status().isNoContent());

        verify(authService).logout(any());
    }
}
