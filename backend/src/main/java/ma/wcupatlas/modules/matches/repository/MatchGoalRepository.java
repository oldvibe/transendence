package ma.wcupatlas.modules.matches.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.MatchGoal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Goals of a match. */
public interface MatchGoalRepository extends JpaRepository<MatchGoal, UUID> {

    /**
     * Goals in time order, with scorer, team and assist fetched in the same query.
     * A goal without added time counts as +0, so 45' comes before 45+2'
     * (PostgreSQL would otherwise sort the missing value last).
     */
    @EntityGraph(attributePaths = {"scorer", "scoringTeam", "assist"})
    @Query("""
            select goal from MatchGoal goal
            where goal.match.id = :matchId
            order by goal.minute, coalesce(goal.addedTime, 0), goal.id
            """)
    List<MatchGoal> findByMatchIdInTimeOrder(@Param("matchId") UUID matchId);
}
