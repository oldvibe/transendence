package ma.wcupatlas.modules.matches.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Player;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlayerRepository extends JpaRepository<Player, UUID> {

    @EntityGraph(attributePaths = "team")
    List<Player> findByTeamIdInOrderByJerseyNumberAsc(Collection<UUID> teamIds);
}
