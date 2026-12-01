package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @Size(max = 120, message = "{validation.size.max}") String displayName,
    @Email(message = "{validation.email}") String email,
    @Size(max = 1024, message = "{validation.size.max}") String image
) {}
