package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
    @NotBlank(message = "{validation.notBlank}") String refreshToken
) {}
