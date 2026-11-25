package ma.wcupatlas.modules.community.repository;

import java.util.*;
import ma.wcupatlas.modules.community.entity.DiscussionReply;
import org.springframework.data.jpa.repository.*;

public interface DiscussionReplyRepository
    extends JpaRepository<DiscussionReply, UUID>
{
    @EntityGraph(attributePaths = "author")
    List<DiscussionReply> findByDiscussionIdOrderByCreatedAtAsc(UUID id);
}
