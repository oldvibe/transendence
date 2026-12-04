package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
    @NotBlank(message = "{validation.notBlank}") String currentPassword,
    @NotBlank(message = "{validation.notBlank}") @Size(min = 8, max = 128, message = "{validation.size.range}") String newPassword
) {}
