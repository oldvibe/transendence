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

	/** Aggregate persisted results for both sides, excluding the current fixture and future results. */
	@Query(value = """
		select side.team_id as "teamId", count(*) as "matchesPlayed",
		 sum(case when side.scored > side.conceded then 1 else 0 end) as wins,
		 sum(case when side.scored = side.conceded then 1 else 0 end) as draws,
		 sum(case when side.scored < side.conceded then 1 else 0 end) as losses,
		 sum(side.scored) as "goalsScored", sum(side.conceded) as "goalsConceded",
		 sum(case when side.conceded = 0 then 1 else 0 end) as "cleanSheets"
		from (
		 select home_team_id as team_id, home_score as scored, away_score as conceded
		 from matches where status = 'COMPLETED' and home_score is not null and away_score is not null
		 and kickoff_at < :cutoff and kickoff_at < :now and home_team_id in (:teamIds)
		 union all
		 select away_team_id as team_id, away_score as scored, home_score as conceded
		 from matches where status = 'COMPLETED' and home_score is not null and away_score is not null
		 and kickoff_at < :cutoff and kickoff_at < :now and away_team_id in (:teamIds)
		) side group by side.team_id
		""", nativeQuery = true)
	List<TeamHistoryProjection> aggregateTeamHistory(@Param("teamIds") Collection<UUID> teamIds,
			@Param("cutoff") Instant cutoff, @Param("now") Instant now);

	/** One row of {@link #aggregateTeamHistory}: totals for one team. */
	interface TeamHistoryProjection {
		UUID getTeamId(); long getMatchesPlayed(); long getWins(); long getDraws(); long getLosses();
		long getGoalsScored(); long getGoalsConceded(); long getCleanSheets();
	}

	/**
	 * Filtered fixture page. City and both team references are fetched with
	 * the page (all to-one joins, so paging stays in SQL) instead of one
	 * query per match while mapping.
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
