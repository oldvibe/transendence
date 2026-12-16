package ma.wcupatlas.modules.matches.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.matches.entity.Match;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Match queries: filtered fixture pages, city fixtures, match counts and team history aggregates. */
public interface MatchRepository extends JpaRepository<Match, UUID>, JpaSpecificationExecutor<Match> {

	/**
	 * Past results of several teams, counted by the database in one query.
	 *
	 * <p>A team can play at home or away, so the inner query has two parts: the
	 * first reads a match from the home side, the second from the away side. Each
	 * row then means "this team scored X and conceded Y", and the outer query
	 * adds up the rows of each team. {@code UNION ALL} and not {@code UNION},
	 * which would remove two matches that ended with the same score.
	 *
	 * <p>Written in SQL, because totals over a {@code UNION} are easier to read that way.
	 *
	 * @param cutoff only matches before this one are counted (the kickoff of the match shown)
	 * @param now    a match that has not been played yet is never counted
	 */
	@Query(value = """
			SELECT side.team_id AS "teamId",
			       count(*) AS "matchesPlayed",
			       sum(CASE WHEN side.scored > side.conceded THEN 1 ELSE 0 END) AS wins,
			       sum(CASE WHEN side.scored = side.conceded THEN 1 ELSE 0 END) AS draws,
			       sum(CASE WHEN side.scored < side.conceded THEN 1 ELSE 0 END) AS losses,
			       sum(side.scored) AS "goalsScored",
			       sum(side.conceded) AS "goalsConceded",
			       sum(CASE WHEN side.conceded = 0 THEN 1 ELSE 0 END) AS "cleanSheets"
			FROM (
			    SELECT home_team_id AS team_id, home_score AS scored, away_score AS conceded
			    FROM matches
			    WHERE status = 'COMPLETED' AND home_score IS NOT NULL AND away_score IS NOT NULL
			      AND kickoff_at < :cutoff AND kickoff_at < :now
			      AND home_team_id IN (:teamIds)
			    UNION ALL
			    SELECT away_team_id AS team_id, away_score AS scored, home_score AS conceded
			    FROM matches
			    WHERE status = 'COMPLETED' AND home_score IS NOT NULL AND away_score IS NOT NULL
			      AND kickoff_at < :cutoff AND kickoff_at < :now
			      AND away_team_id IN (:teamIds)
			) side
			GROUP BY side.team_id
			""", nativeQuery = true)
	List<TeamHistoryProjection> aggregateTeamHistory(@Param("teamIds") Collection<UUID> teamIds,
			@Param("cutoff") Instant cutoff, @Param("now") Instant now);

	/**
	 * One row of {@link #aggregateTeamHistory}: totals for one team. Spring Data
	 * fills it by matching each getter with the column of the same name.
	 */
	interface TeamHistoryProjection {
		UUID getTeamId();

		long getMatchesPlayed();

		long getWins();

		long getDraws();

		long getLosses();

		long getGoalsScored();

		long getGoalsConceded();

		long getCleanSheets();
	}

	/**
	 * One page of matches that fit the filters.
	 *
	 * <p>{@code @EntityGraph} loads the city and both teams in the same query.
	 * Without it, JPA would send extra queries for every match. Each match has
	 * only one city and two teams, so the joins add no rows and the LIMIT of the
	 * page is still correct.
	 */
	@EntityGraph(attributePaths = {"city", "homeTeamReference", "awayTeamReference"})
	Page<Match> findAll(Specification<Match> specification, Pageable pageable);

	/** City fixtures view — GET /api/v1/cities/{cityId}/matches; same fetch plan as the filtered findAll above. */
	@EntityGraph(attributePaths = {"city", "homeTeamReference", "awayTeamReference"})
	Page<Match> findByCityId(UUID cityId, Pageable pageable);

	/**
	 * Match totals for a page of cities. A grouped query prevents one count query
	 * per city when serializing {@code CityDto.matchCount}.
	 */
	@Query("""
			select m.city.id as cityId, count(m) as matchCount
			from Match m
			where m.city.id in :cityIds
			group by m.city.id
			""")
	List<CityMatchCount> countByCityIdIn(@Param("cityIds") Collection<UUID> cityIds);

	/** One row of {@link #countByCityIdIn}: number of matches in one city. */
	interface CityMatchCount {
		UUID getCityId();

		long getMatchCount();
	}
}
