package ma.wcupatlas.modules.chat.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * A chat thread. Participants are the only users allowed to read from or post
 * to the conversation; the owning side of the relationship lives on
 * {@link ConversationParticipant}.
 *
 * <p>{@code title} is optional: direct conversations are usually displayed
 * from the other participant's profile, while group conversations carry a
 * name.
 *
 * <p>The single {@link ConversationType#GLOBAL} conversation has no creator
 * and no participants; it is the shared thread every authenticated user reads
 * and writes. All other conversations always have a creator.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "conversations")
public class Conversation extends AuditableEntity 
{

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private ConversationType type = ConversationType.GROUP;

    @Column(length = 120)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    @OneToMany(mappedBy = "conversation", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<ConversationParticipant> participants = new LinkedHashSet<>();

    /**
     * Adds a participant and keeps both sides of the association in sync.
     */
    public void addParticipant(ConversationParticipant participant) 
    {
        participants.add(participant);
        participant.setConversation(this);
    }

    /**
     * Removes a participant and keeps both sides of the association in sync.
     */
    public void removeParticipant(ConversationParticipant participant) 
    {
        participants.remove(participant);
        participant.setConversation(null);
    }
}
