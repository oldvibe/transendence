package ma.wcupatlas.modules.community.repository;

import java.util.*;
import ma.wcupatlas.modules.community.entity.Discussion;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface DiscussionRepository extends JpaRepository<Discussion, UUID> {
    @EntityGraph(attributePaths = "author")
    Page<Discussion> findByChannelId(UUID id, Pageable p);

    @EntityGraph(attributePaths = { "channel", "author" })
    Optional<Discussion> findById(UUID id);
}
