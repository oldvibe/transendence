package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;

public record RegisterRequest(
    @NotBlank(message = "email: must not be blank") @Email(message = "email: must be a valid email") String email,
    @NotBlank(message = "password: must not be blank") @Size(min = 8, max = 128, message = "password: size must be between 8 and 128") String password,
    @NotBlank(message = "displayName: must not be blank") String displayName
) {}
