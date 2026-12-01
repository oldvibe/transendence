package ma.wcupatlas.modules.community.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.*;

public final class CommunityDtos {

    private CommunityDtos() {}

    public record CreateChannel(
        @NotBlank @Size(max = 80) String name,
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
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 8000) String body
    ) {}

    public record CreateReply(@NotBlank @Size(max = 8000) String body) {}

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
