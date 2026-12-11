package ma.wcupatlas.modules.community.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "discussion_replies")
public class DiscussionReply extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "discussion_id")
    private Discussion discussion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "deleted_at")
    private Instant deletedAt;
}
