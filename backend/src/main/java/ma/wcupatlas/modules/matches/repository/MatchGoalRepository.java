package ma.wcupatlas.modules.matches.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.MatchGoal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/** Goals of a match. */
public interface MatchGoalRepository extends JpaRepository<MatchGoal, UUID> {

    /** Goals in time order, with scorer, team and assist fetched in the same query. */
    @EntityGraph(attributePaths = {"scorer", "scoringTeam", "assist"})
    List<MatchGoal> findByMatchIdOrderByMinuteAscAddedTimeAsc(UUID matchId);
}
