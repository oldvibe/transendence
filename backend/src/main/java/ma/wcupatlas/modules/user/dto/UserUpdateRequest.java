package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.Size;

/** Editable profile fields. The photo is not one of them: it is only set by uploading a file. */
public record UserUpdateRequest(
    @Size(max = 120, message = "Keep the display name at 120 characters or fewer.") String displayName
) {}
