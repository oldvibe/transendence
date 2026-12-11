package ma.wcupatlas.modules.community.repository;

import java.util.*;
import ma.wcupatlas.modules.community.entity.Discussion;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface DiscussionRepository extends JpaRepository<Discussion, UUID> {
    @EntityGraph(attributePaths = "author")
    Page<Discussion> findByChannelIdAndDeletedAtIsNull(UUID id, Pageable p);

    @EntityGraph(attributePaths = { "channel", "author" })
    Optional<Discussion> findByIdAndDeletedAtIsNull(UUID id);

    @EntityGraph(attributePaths = { "channel", "author" })
    @Query("""
        select discussion from Discussion discussion
        where :hidden is null
           or (:hidden = true and discussion.deletedAt is not null)
           or (:hidden = false and discussion.deletedAt is null)
        """)
    Page<Discussion> findForModeration(@Param("hidden") Boolean hidden, Pageable pageable);
}
