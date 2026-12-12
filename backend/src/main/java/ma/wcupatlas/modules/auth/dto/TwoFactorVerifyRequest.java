package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record TwoFactorVerifyRequest(
    @NotBlank(message = "Verification code is required.") String code
) {}
