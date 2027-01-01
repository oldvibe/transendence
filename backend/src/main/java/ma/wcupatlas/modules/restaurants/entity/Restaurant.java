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

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "restaurants")
public class Restaurant extends CatalogItem {

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private Cuisine cuisine;

	@Enumerated(EnumType.STRING)
	@Column(name = "price_level")
	private PriceRange priceRange;

	@Column(name = "rating_avg", precision = 3, scale = 2)
	private BigDecimal ratingAvg;

	@Column(name = "distance_km", nullable = false, precision = 7, scale = 2)
	private BigDecimal distanceKm;

	@Column(name = "rating_count", nullable = false)
	private Integer ratingCount = 0;

	@Column(length = 500)
	private String address;
}
