package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
    @NotBlank(message = "{login.emailRequired}") String email,
    @NotBlank(message = "{login.passwordRequired}") String password
) {}
