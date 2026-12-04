package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ChangeEmailRequest(
    @NotBlank(message = "{validation.notBlank}") @Email(message = "{validation.email}") String email,
    @NotBlank(message = "{validation.notBlank}") String currentPassword
) {}
