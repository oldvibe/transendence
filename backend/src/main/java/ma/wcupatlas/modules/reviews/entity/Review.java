package ma.wcupatlas.modules.reviews.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.*;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reviews")
public class Review extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type")
    private ReviewTargetType targetType;

    @Column(name = "target_id")
    private UUID targetId;

    @Column(name = "overall_rating")
    private BigDecimal overallRating;

    @Column(name = "location_rating")
    private BigDecimal locationRating;

    @Column(name = "value_rating")
    private BigDecimal valueRating;

    @Column(name = "transport_rating")
    private BigDecimal transportRating;

    @Column(columnDefinition = "text")
    private String comment;
}
