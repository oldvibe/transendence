package ma.wcupatlas.modules.restaurants.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.wcupatlas.modules.catalog.entity.CatalogItem;

/**
 * V2 table `restaurants` (owner: M3 — me). Extends {@link CatalogItem}.
 * Enum name is {@link PriceRange} (matches API param `?priceRange=`) but the
 * DB column stays `price_level` per docs/database.md.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "restaurants")
public class Restaurant extends CatalogItem {

	@Column(nullable = false)
	private String cuisine;

	@Enumerated(EnumType.STRING)
	@Column(name = "price_level", nullable = false)
	private PriceRange priceRange;

	@Column(name = "rating_avg", nullable = false, precision = 3, scale = 2)
	private BigDecimal ratingAvg;

	/** Distance to the city's PRIMARY stadium, in km — document in handoff. */
	@Column(name = "distance_km", nullable = false, precision = 7, scale = 2)
	private BigDecimal distanceKm;
}
