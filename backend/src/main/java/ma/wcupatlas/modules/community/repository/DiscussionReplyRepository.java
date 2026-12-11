package ma.wcupatlas.modules.community.repository;

import java.util.*;
import ma.wcupatlas.modules.community.entity.DiscussionReply;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.*;

public interface DiscussionReplyRepository
    extends JpaRepository<DiscussionReply, UUID>
{
    @EntityGraph(attributePaths = "author")
    List<DiscussionReply> findByDiscussionIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID id);

    @EntityGraph(attributePaths = "author")
    @Query("""
        select reply from DiscussionReply reply
        where :hidden is null
           or (:hidden = true and reply.deletedAt is not null)
           or (:hidden = false and reply.deletedAt is null)
        """)
    Page<DiscussionReply> findForModeration(@Param("hidden") Boolean hidden, Pageable pageable);
}
