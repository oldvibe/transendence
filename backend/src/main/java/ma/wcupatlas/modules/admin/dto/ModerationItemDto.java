package ma.wcupatlas.modules.admin.dto;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ModerationItemDto(
    UUID id,
    ModerationType type,
    String title,
    String content,
    UUID authorId,
    String authorName,
    OffsetDateTime createdAt,
    Instant hiddenAt
) {
}
