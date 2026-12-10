package ma.wcupatlas.modules.community.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import java.time.OffsetDateTime;
import org.hibernate.annotations.CreationTimestamp;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommunityMemberRepository
    extends
        JpaRepository<
            CommunityMemberRepository.Member,
            CommunityMemberRepository.MemberId
        >
{
    boolean existsByIdChannelIdAndIdUserId(UUID channelId, UUID userId);
    void deleteByIdChannelIdAndIdUserId(UUID channelId, UUID userId);

    @Entity
    @Table(name = "community_members")
    class Member {

        @EmbeddedId
        private MemberId id;

        @CreationTimestamp
        @Column(name = "created_at", nullable = false, updatable = false)
        private OffsetDateTime createdAt;

        protected Member() {}

        public Member(MemberId id) {
            this.id = id;
        }
    }

    @Embeddable
    class MemberId implements java.io.Serializable {

        @Column(name = "channel_id")
        private UUID channelId;

        @Column(name = "user_id")
        private UUID userId;

        protected MemberId() {}

        public MemberId(UUID channelId, UUID userId) {
            this.channelId = channelId;
            this.userId = userId;
        }

        public UUID getChannelId() {
            return channelId;
        }

        public UUID getUserId() {
            return userId;
        }

        @Override
        public boolean equals(Object other) {
            return (
                other instanceof MemberId that &&
                Objects.equals(channelId, that.channelId) &&
                Objects.equals(userId, that.userId)
            );
        }

        @Override
        public int hashCode() {
            return Objects.hash(channelId, userId);
        }
    }
}
