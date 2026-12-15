package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;

public record RegisterRequest(
    @NotBlank(message = "{login.emailRequired}") @Email(message = "{validation.email}")
    @Size(max = 255, message = "{validation.size.max}") String email,
    @NotBlank(message = "{login.passwordRequired}") @Size(min = 8, message = "{validation.size.range}") String password,
    @NotBlank(message = "{register.displayNameRequired}")
    @Size(min = 3, max = 50, message = "{register.displayNameSize}") String displayName,
    @AssertTrue(message = "You must accept the terms") boolean termsAccepted
) {
    public RegisterRequest {
        // Validate the same display name that will be stored by the service.
        displayName = displayName == null ? null : displayName.trim();
    }
}
