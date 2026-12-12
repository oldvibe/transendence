package ma.wcupatlas.modules.admin.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateModerationRequest(@NotNull Boolean hidden) {
}
