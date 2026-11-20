package ma.wcupatlas.modules.matches.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.MatchGoal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchGoalRepository extends JpaRepository<MatchGoal, UUID> {
    @EntityGraph(attributePaths = {"scorer", "scoringTeam", "assist"})
    List<MatchGoal> findByMatchIdOrderByMinuteAscAddedTimeAsc(UUID matchId);
}
