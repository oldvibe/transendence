package ma.wcupatlas.modules.community.repository;

import java.util.*;
import ma.wcupatlas.modules.community.entity.CommunityChannel;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface CommunityChannelRepository
    extends JpaRepository<CommunityChannel, UUID>
{
    @EntityGraph(attributePaths = { "city", "createdBy" })
    Page<CommunityChannel> findAll(Pageable p);

    @EntityGraph(attributePaths = { "city", "createdBy" })
    Optional<CommunityChannel> findById(UUID id);

    List<CommunityChannel> findByCreatedById(UUID userId);
}
