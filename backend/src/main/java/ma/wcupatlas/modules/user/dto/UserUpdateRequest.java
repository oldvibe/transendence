package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Size;

public record UserUpdateRequest(
    @Size(min = 3, max = 120, message = "{register.displayNameSize}") String displayName
) {
    public UserUpdateRequest {
        displayName = displayName == null ? null : displayName.trim();
    }
}
