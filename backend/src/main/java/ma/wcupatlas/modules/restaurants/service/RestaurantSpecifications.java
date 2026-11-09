package ma.wcupatlas.modules.restaurants.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import org.springframework.data.jpa.domain.Specification;

/**
 * Restaurant filter specifications — T6.1. Every filter is optional: null = no
 * predicate, so "no filters" returns the full paginated list. minRating is
 * inclusive; cuisine matches case-insensitively as a contains-query. Same
 * pattern as {@link ma.wcupatlas.modules.hotels.service.HotelSpecifications}.
 */
public final class RestaurantSpecifications {

	private RestaurantSpecifications() {
	}

	public static Specification<Restaurant> of(RestaurantQuery q) {
		return hasCity(q.cityId())
				.and(cuisineContains(q.cuisine()))
				.and(hasPriceRange(q.priceRange() == null ? null : q.priceRange().toEnum()))
				.and(ratingAtLeast(q.minRating()));
	}

	private static Specification<Restaurant> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<Restaurant> cuisineContains(String cuisine) {
		return (root, query, cb) -> {
			if (cuisine == null) {
				return null;
			}
			// Treat user input as literal text, not a SQL LIKE pattern.
			String escaped = cuisine.toLowerCase(Locale.ROOT)
					.replace("\\", "\\\\")
					.replace("%", "\\%")
					.replace("_", "\\_");
			return cb.like(cb.lower(root.get("cuisine")), "%" + escaped + "%", '\\');
		};
	}

	private static Specification<Restaurant> hasPriceRange(ma.wcupatlas.modules.restaurants.entity.PriceRange priceRange) {
		return (root, query, cb) -> priceRange == null ? null : cb.equal(root.get("priceRange"), priceRange);
	}

	private static Specification<Restaurant> ratingAtLeast(BigDecimal minRating) {
		return (root, query, cb) -> minRating == null ? null
				: cb.greaterThanOrEqualTo(root.get("ratingAvg"), minRating);
	}
}
