package ma.wcupatlas.modules.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TwoFactorCodeRequest(
    @NotBlank(message = "{validation.notBlank}")
    @Pattern(regexp = "\\d{6}", message = "{error.auth.twoFactorInvalidCode}")
    String code
) {}
