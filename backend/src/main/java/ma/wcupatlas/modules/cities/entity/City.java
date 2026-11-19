package ma.wcupatlas.modules.cities.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * World Cup host city — V1 table `cities` (owner: M1).
 * Column names per docs/database.md V1 spec; M1 must confirm exact names
 * when filling V1 (see docs/todo-m3-catalog.md blockers). `ddl-auto: validate`
 * will catch any drift the moment V1 lands.
 */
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

	/** NUMERIC(9,6) — max ±999.999999 with 6 decimals. */
	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal lat;

	/** NUMERIC(9,6) — max ±999.999999 with 6 decimals. */
	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal lon;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "image_url")
	private String imageUrl;
}
