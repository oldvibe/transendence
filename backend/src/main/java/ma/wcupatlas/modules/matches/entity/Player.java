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

/** Member of a national team, with tournament statistics shown on the match detail page. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "players")
public class Player extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    @Column(nullable = false)
    private String name;

    @Column(name = "jersey_number", nullable = false)
    private int jerseyNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PlayerPosition position;

    @Column(nullable = false)
    private int goals;
    @Column(nullable = false)
    private int assists;
    @Column(name = "yellow_cards", nullable = false)
    private int yellowCards;
    @Column(name = "red_cards", nullable = false)
    private int redCards;
    @Column(nullable = false)
    private int starts;
    @Column(name = "minutes_played", nullable = false)
    private int minutesPlayed;
}
