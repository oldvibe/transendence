package ma.wcupatlas.modules.friend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * A friendship request between two users. The row is directed:
 * {@code requester} sent the friend request and {@code addressee} received it,
 * so pending requests can be listed per recipient. A row is only a friendship
 * once its status is {@link FriendStatus#ACCEPTED}; accepted friendships are
 * valid in both directions.
 *
 * <p>A user cannot befriend themselves and a pair of users has at most one
 * friendship row; both rules are enforced by the database.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "friends")
public class Friend extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "addressee_id", nullable = false)
    private User addressee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "text")
    private FriendStatus status = FriendStatus.PENDING;
}
