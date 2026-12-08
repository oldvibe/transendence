package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @Size(max = 120, message = "Keep the display name at 120 characters or fewer.") String displayName,
    @Email(message = "Please enter a valid email address.") String email,
    @Size(max = 1024, message = "Keep the image address at 1024 characters or fewer.") String image
) {}
