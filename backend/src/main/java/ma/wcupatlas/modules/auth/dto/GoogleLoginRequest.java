package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record GoogleLoginRequest(@NotBlank(message = "Google sign-in couldn't complete. Please try again.") String idToken) {}

