package ma.wcupatlas.modules.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * A single message posted in a {@link Conversation}. The id and
 * {@code createdAt} come from {@link AuditableEntity}; the conversation, the
 * sender and the message content belong to this entity.
 *
 * <p>{@code conversation} is optional at the mapping level because
 * {@code chat_messages} predates the conversation model and legacy rows have no
 * conversation. Every message written by {@code MessageService} is attached to
 * one.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "chat_messages")
public class ChatMessage extends AuditableEntity 
{

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    private Conversation conversation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(nullable = false, columnDefinition = "text")
    private String content;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
