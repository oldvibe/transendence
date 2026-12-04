package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.ConversationType;

/**
 * Request/response payloads for conversation management. The creator and
 * requester are always resolved from the authenticated user, so they are not
 * part of the requests.
 */
public final class ChatDtos {

    private ChatDtos() {
    }

    /**
     * Creates a conversation. The creator is added automatically and must not
     * be listed in {@code participantIds}; a direct conversation accepts
     * exactly one other participant.
     */
    public record CreateConversation(
        @NotNull(message = "type: is required") ConversationType type,
        @Size(max = 120, message = "title: size must be at most 120") String title,
        @NotEmpty(message = "participantIds: must not be empty") Set<UUID> participantIds
    ) {
    }

    public record AddParticipant(@NotNull(message = "userId: is required") UUID userId) {
    }

    public record Participant(
        UUID userId,
        String displayName,
        OffsetDateTime joinedAt
    ) {
    }

    public record ConversationResponse(
        UUID id,
        ConversationType type,
        String title,
        UUID createdBy,
        Set<Participant> participants,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {
    }
}
