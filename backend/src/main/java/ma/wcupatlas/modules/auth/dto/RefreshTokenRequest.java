package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
    @NotBlank(message = "Your sign-in session is required. Please try signing in again.") String refreshToken
) {}
