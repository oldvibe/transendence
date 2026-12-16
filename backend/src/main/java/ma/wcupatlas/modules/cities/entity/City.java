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
 * World Cup host city — V1 table `cities` ({@code image_url} added in V28).
 * {@code ddl-auto: validate} checks this mapping against the migrations at boot.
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

	/** Position of the stadium, which can be far from the city centre; null when unknown. */
	@Column(name = "stadium_lat", precision = 9, scale = 6)
	private BigDecimal stadiumLat;

	@Column(name = "stadium_lon", precision = 9, scale = 6)
	private BigDecimal stadiumLon;

	/** {@code OPERATIONAL} or {@code UNDER_CONSTRUCTION} (V30 CHECK); null when unknown. */
	@Column(name = "stadium_status", columnDefinition = "text")
	private String stadiumStatus;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "image_url")
	private String imageUrl;
}
