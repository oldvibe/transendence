package ma.wcupatlas.modules.matches.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.MatchLineup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Stored starting lineups of a match. */
public interface MatchLineupRepository extends JpaRepository<MatchLineup, UUID> {

    /** Lineups ordered by team name, with team, captain and players fetched in the same query. */
    @EntityGraph(attributePaths = {"team", "captain", "players"})
    List<MatchLineup> findByMatchIdOrderByTeamNameAsc(UUID matchId);
}
