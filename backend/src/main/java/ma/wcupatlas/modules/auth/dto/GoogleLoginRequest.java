package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleLoginRequest(@NotBlank(message = "{validation.notBlank}") String idToken) {}

