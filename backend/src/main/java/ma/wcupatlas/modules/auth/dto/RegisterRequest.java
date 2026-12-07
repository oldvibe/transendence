package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.AssertTrue;

public record RegisterRequest(
    @NotBlank(message = "{validation.notBlank}") @Email(message = "{validation.email}") String email,
    @NotBlank(message = "{validation.notBlank}") @Size(min = 8, max = 128, message = "{validation.size.range}") String password,
    @NotBlank(message = "{validation.notBlank}") String displayName,
    @AssertTrue(message = "You must accept the terms") boolean termsAccepted
) {}
