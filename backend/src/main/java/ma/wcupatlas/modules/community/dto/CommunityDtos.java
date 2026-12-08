package ma.wcupatlas.modules.community.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.*;

public final class CommunityDtos {

    private CommunityDtos() {}

    public record CreateChannel(
        @NotBlank(message = "Channel name is required.") @Size(max = 80, message = "Keep the channel name at 80 characters or fewer.") String name,
        @Size(max = 500) String description,
        UUID cityId
    ) {}

    public record Channel(
        UUID id,
        String name,
        String description,
        UUID cityId,
        String cityName,
        UUID createdBy,
        OffsetDateTime createdAt,
        boolean joined
    ) {}

    public record CreateDiscussion(
        @NotBlank(message = "Discussion title is required.") @Size(max = 160, message = "Keep the title at 160 characters or fewer.") String title,
        @NotBlank(message = "Discussion body is required.") @Size(max = 8000, message = "Keep the discussion at 8000 characters or fewer.") String body
    ) {}

    public record CreateReply(@NotBlank(message = "Reply text is required.") @Size(max = 8000, message = "Keep the reply at 8000 characters or fewer.") String body) {}

    public record Discussion(
        UUID id,
        UUID channelId,
        UUID authorId,
        String authorName,
        String title,
        String body,
        OffsetDateTime createdAt
    ) {}

    public record DiscussionDetail(
        Discussion discussion,
        List<Reply> replies
    ) {}

    public record Reply(
        UUID id,
        UUID authorId,
        String authorName,
        String body,
        OffsetDateTime createdAt
    ) {}
}
