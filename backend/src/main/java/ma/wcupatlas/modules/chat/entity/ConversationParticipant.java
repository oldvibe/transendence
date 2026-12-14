package ma.wcupatlas.modules.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * Membership of a user in a {@link Conversation}. A user can join a given
 * conversation only once, which the unique constraint enforces at the
 * database level.
 *
 * <p>{@code createdAt} from {@link AuditableEntity} is the moment the user
 * joined the conversation.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
    name = "conversation_participants",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_conversation_participants_conversation_user",
        columnNames = { "conversation_id", "user_id" }
    )
)
public class ConversationParticipant extends AuditableEntity 
{

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
