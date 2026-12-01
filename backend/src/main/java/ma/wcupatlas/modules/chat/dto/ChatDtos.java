package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {}

    public record Send(@NotBlank @Size(max = 4000) String body) {}

    public record Message(
        UUID id,
        UUID channelId,
        UUID authorId,
        String authorName,
        String body,
        OffsetDateTime createdAt
    ) {}
}
