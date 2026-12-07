package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ChangeEmailRequest(
    @NotBlank(message = "Email is required.") @Email(message = "Please enter a valid email address.") String email,
    @NotBlank(message = "Your current password is required.") String currentPassword
) {}
