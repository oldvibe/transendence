package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @Size(max = 120, message = "displayName: size must be between 1 and 120") String displayName,
    @Email(message = "email: must be a valid email") String email,
    @Size(max = 1024, message = "image: size must be at most 1024") String image
) {}
