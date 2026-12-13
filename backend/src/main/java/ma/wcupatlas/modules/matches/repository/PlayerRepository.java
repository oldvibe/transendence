package ma.wcupatlas.modules.matches.repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Player;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Team squads. */
public interface PlayerRepository extends JpaRepository<Player, UUID> {

    /** One team's squad in jersey-number order. */
    List<Player> findByTeamIdOrderByJerseyNumberAsc(UUID teamId);

    /** Squads of several teams in one query, with the team fetched for grouping. */
    @EntityGraph(attributePaths = "team")
    List<Player> findByTeamIdInOrderByJerseyNumberAsc(Collection<UUID> teamIds);
}
