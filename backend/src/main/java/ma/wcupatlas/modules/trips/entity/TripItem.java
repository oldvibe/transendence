package ma.wcupatlas.modules.trips.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** One entry on a trip day; {@code refId} points to the catalog row and is null for a NOTE. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "trip_items")
public class TripItem extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trip_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Trip trip;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_type", nullable = false)
    private TripItemType type;

    @Column(name = "ref_id")
    private UUID refId;

    @Column(name = "item_date", nullable = false)
    private LocalDate date;

    @Column(name = "item_time")
    private LocalTime time;

    @Column(nullable = false)
    private int position;

    @Column(columnDefinition = "text")
    private String note;
}
