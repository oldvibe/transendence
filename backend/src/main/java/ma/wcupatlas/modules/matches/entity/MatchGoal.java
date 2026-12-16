package ma.wcupatlas.modules.matches.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;

/** One goal of a match: scorer, team credited with it, optional assist and the minute it was scored. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "match_goals")
public class MatchGoal extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scorer_id", nullable = false)
    private Player scorer;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scoring_team_id", nullable = false)
    private Team scoringTeam;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assist_id")
    private Player assist;

    @Column(nullable = false)
    private int minute;
    @Column(name = "added_time")
    private Integer addedTime;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GoalType type;
}
