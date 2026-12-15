package ma.wcupatlas.modules.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.shared.entity.AuditableEntity;

/**
 * Base for all catalog items (hotels, restaurants, transport options, places).
 * Maps the shared columns V2 duplicates into every catalog table (no
 * inheritance strategy in SQL — each concrete table owns its columns; rule:
 * no {@code @OneToMany} anywhere).
 *
 * The city association is the V2 `city_id` FK → `cities(id)`, indexed in V2
 * (T2.2). LAZY per rule 3.
 *
 * Per-entity fields (distance, ratings, prices, type enums) live on the
 * concrete entities (T1.4) — only hotels/restaurants carry distance, so it
 * is NOT forced onto every subclass here.
 */
@Getter
@Setter
@NoArgsConstructor
@MappedSuperclass
public abstract class CatalogItem extends AuditableEntity {

	@Column(nullable = false)
	private String name;

	@Column(columnDefinition = "text")
	private String description;

	@Column(name = "image_url")
	private String imageUrl;

	/** NUMERIC(9,6) — rule 2. */
	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal latitude;

	/** NUMERIC(9,6) — rule 2. */
	@Column(nullable = false, precision = 9, scale = 6)
	private BigDecimal longitude;

	/**
	 * False for a row whose real-world existence could not be verified (V30).
	 * It is left out of lists but stays readable by id for trips that saved it.
	 */
	@Column(nullable = false)
	private boolean listed = true;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "city_id", nullable = false)
	private City city;
}
