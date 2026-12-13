package ma.wcupatlas.modules.user.dto;

import jakarta.validation.constraints.NotBlank;

public record DeleteUser(
    @NotBlank(message = "Your password is required.") String password
) {}