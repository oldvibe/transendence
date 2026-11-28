package ma.wcupatlas.modules.community.entity;

import jakarta.persistence.*;
import lombok.*;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.entity.AuditableEntity;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "community_channels")
public class CommunityChannel extends AuditableEntity {

    @Column(nullable = false, length = 80)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "city_id")
    private City city;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;
}
