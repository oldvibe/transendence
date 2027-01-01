package ma.wcupatlas.modules.cities.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cities")
public class City extends AuditableEntity {

	@Column(nullable = false)
	private String name;

	@Column(nullable = false, unique = true)
	private String slug;

	@Column(name = "stadium_name")
	private String stadiumName;

	@Column(name = "stadium_capacity")
	private Integer stadiumCapacity;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal lat;

	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal lon;

	@Column(name = "stadium_lat", precision = 9, scale = 6)
	private BigDecimal stadiumLat;

	@Column(name = "stadium_lon", precision = 9, scale = 6)
	private BigDecimal stadiumLon;

	@Column(name = "stadium_status", columnDefinition = "text")
	private String stadiumStatus;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "image_url")
	private String imageUrl;
}
