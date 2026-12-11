package ma.wcupatlas.modules.admin.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateUserRolesRequest(
    @NotEmpty
    @Size(max = 2)
    List<@NotNull @Pattern(regexp = "USER|ADMIN") String> roles
) {
}
