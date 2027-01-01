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
 * One row of {@code hotels}; the shared columns are in {@link CatalogItem}.
 *
 * <p>Prices and distances are {@code BigDecimal} and not {@code double}, which
 * cannot store a value such as 0.10 exactly.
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

	@Column
	private Integer stars;

	@Column(name = "price_per_night", precision = 12, scale = 2)
	private BigDecimal pricePerNight;

	@Column(name = "rating_avg", precision = 3, scale = 2)
	private BigDecimal ratingAvg;

	@Column(name = "distance_km", nullable = false, precision = 7, scale = 2)
	private BigDecimal distanceKm;

	@Column(name = "distance_to_transport_km", precision = 7, scale = 2)
	private BigDecimal distanceToTransportKm;

	@Column(name = "rating_count", nullable = false)
	private Integer ratingCount = 0;

	@Column(length = 500)
	private String address;
}
