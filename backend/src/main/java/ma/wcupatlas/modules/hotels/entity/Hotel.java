package ma.wcupatlas.modules.hotels.entity;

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
 * V2 table `hotels` (owner: M3 — me). Extends {@link CatalogItem} for
 * name/description/image_url/lat/lon/city_id (columns duplicated per table).
 * Scales per frozen rule 2: price (12,2), rating (3,2), distance km (7,2).
 * CHECKs (stars 1–5, rating 0–5, type whitelist) live in V2.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "hotels")
public class Hotel extends CatalogItem {

	@Enumerated(EnumType.STRING)
	@Column(name = "type", nullable = false)
	private HotelType type;

	/** 1–5, enforced by V2 CHECK; nullable (hostels may be unrated). */
	@Column
	private Integer stars;

	@Column(name = "price_per_night", nullable = false, precision = 12, scale = 2)
	private BigDecimal pricePerNight;

	@Column(name = "rating_avg", precision = 3, scale = 2)
	private BigDecimal ratingAvg;

	/** Distance to the city's PRIMARY stadium, in km — document in handoff. */
	@Column(name = "distance_km", nullable = false, precision = 7, scale = 2)
	private BigDecimal distanceKm;

	@Column(name = "distance_to_transport_km", precision = 7, scale = 2)
	private BigDecimal distanceToTransportKm;

	@Column(name = "rating_count", nullable = false)
	private Integer ratingCount = 0;

	@Column(nullable = false)
	private String address = "";
}
