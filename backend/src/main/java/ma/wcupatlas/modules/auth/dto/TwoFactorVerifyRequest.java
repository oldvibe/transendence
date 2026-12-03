package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record TwoFactorVerifyRequest(
    @NotBlank(message = "{validation.notBlank}") String twoFactorToken,
    @NotBlank(message = "{validation.notBlank}") String code
) {}
