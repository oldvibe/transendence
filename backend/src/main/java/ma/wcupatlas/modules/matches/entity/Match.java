package ma.wcupatlas.modules.matches.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * World Cup fixture — V1 table `matches` (owner: M1).
 * Column names per docs/database.md V1 spec; M1 must confirm exact names
 * when filling V1. `stage` is stored as TEXT via {@link MatchStage} — the
 * CHECK whitelist M1 writes in V1 must match the enum values exactly.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "matches")
public class Match extends AuditableEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false)
	private City city;

	@Column(name = "match_code", nullable = false, unique = true)
	private String matchCode;

	/** Legacy display text retained for migration audit and historical fallbacks. */
	@Column(name = "home_team")
	private String homeTeam;

	/** Legacy display text retained for migration audit and historical fallbacks. */
	@Column(name = "away_team")
	private String awayTeam;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "home_team_id")
	private Team homeTeamReference;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "away_team_id")
	private Team awayTeamReference;

	@Column(name = "kickoff_at", nullable = false)
	private Instant kickoffAt;

	@Column(name = "group_code", length = 1)
	private String groupCode;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MatchStatus status = MatchStatus.SCHEDULED;

	@Column(name = "home_score")
	private Integer homeScore;

	@Column(name = "away_score")
	private Integer awayScore;

	/** Rule 1: STRING, never ORDINAL. */
	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private MatchStage stage;
}
