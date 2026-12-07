package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record TwoFactorVerifyRequest(
    @NotBlank(message = "Your sign-in session is required. Please try signing in again.") String twoFactorToken,
    @NotBlank(message = "Verification code is required.") String code
) {}
