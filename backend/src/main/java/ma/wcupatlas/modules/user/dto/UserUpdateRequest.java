package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Size;

/** Editable profile fields. The photo is not one of them: it is only set by uploading a file. */
public record UserUpdateRequest(
    @Size(min = 3, max = 120, message = "{register.displayNameSize}") String displayName
) {
    public UserUpdateRequest {
        // Validate the same display name that will be stored by the service.
        displayName = displayName == null ? null : displayName.trim();
    }
}
