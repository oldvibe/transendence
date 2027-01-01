package ma.wcupatlas.modules.matches.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.MatchLineup;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchLineupRepository extends JpaRepository<MatchLineup, UUID> {

    @EntityGraph(attributePaths = {"team", "captain", "players"})
    List<MatchLineup> findByMatchIdOrderByTeamNameAsc(UUID matchId);
}
