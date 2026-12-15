package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangeEmailRequest(
    @NotBlank(message = "Email is required.") @Email(message = "Please enter a valid email address.")
    @Size(max = 255, message = "Please enter a valid email address.") String email,
    @NotBlank(message = "Your current password is required.") String currentPassword
) {}
