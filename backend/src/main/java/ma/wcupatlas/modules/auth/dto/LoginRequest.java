package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "{validation.notBlank}") String email,
    @NotBlank(message = "{validation.notBlank}") String password
) {}
