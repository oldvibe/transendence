package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TwoFactorDisableRequest(
    @NotBlank(message = "{validation.notBlank}") String currentPassword,
    @NotBlank(message = "{validation.notBlank}")
    @Pattern(regexp = "\\d{6}", message = "{error.auth.twoFactorInvalidCode}")
    String code
) {}
