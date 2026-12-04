package ma.wcupatlas.modules.restaurants.service;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Locale;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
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
		return of(q, "en");
	}

	public static Specification<Restaurant> of(RestaurantQuery q, String language) {
		return hasCity(q.cityId())
				.and(hasCuisine(q.cuisine() == null ? null : q.cuisine().toEnum()))
				.and(hasPriceRange(q.priceRange() == null ? null : q.priceRange().toEnum()))
				.and(ratingAtLeast(q.minRating()))
				.and(distanceToStadiumAtMost(q.maxDistanceToStadiumKm()))
				.and(nameContains(q.search(), language));
	}

	private static Specification<Restaurant> nameContains(String search, String language) {
		return (root, query, cb) -> {
			if (search == null) return null;
			String escaped = search.toLowerCase(Locale.ROOT).replace("\\", "\\\\")
					.replace("%", "\\%").replace("_", "\\_");
			String pattern = "%" + escaped + "%";
			var original = cb.like(cb.lower(root.get("name")), pattern, '\\');
			if ("en".equals(language)) return original;
			var translated = query.subquery(UUID.class);
			var translation = translated.from(CatalogTranslation.class);
			translated.select(translation.get("resourceId")).where(
					cb.equal(translation.get("resourceId"), root.get("id")),
					cb.equal(translation.get("resourceType"), TranslatableResource.RESTAURANT),
					cb.equal(translation.get("language"), language),
					cb.like(cb.lower(translation.get("name")), pattern, '\\'));
			return cb.or(original, cb.exists(translated));
		};
	}

	private static Specification<Restaurant> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	private static Specification<Restaurant> hasCuisine(ma.wcupatlas.modules.restaurants.entity.Cuisine cuisine) {
		return (root, query, cb) -> cuisine == null ? null : cb.equal(root.get("cuisine"), cuisine);
	}

	private static Specification<Restaurant> hasPriceRange(ma.wcupatlas.modules.restaurants.entity.PriceRange priceRange) {
		return (root, query, cb) -> priceRange == null ? null : cb.equal(root.get("priceRange"), priceRange);
	}

	private static Specification<Restaurant> ratingAtLeast(BigDecimal minRating) {
		return (root, query, cb) -> minRating == null ? null
				: cb.greaterThanOrEqualTo(root.get("ratingAvg"), minRating);
	}

	private static Specification<Restaurant> distanceToStadiumAtMost(BigDecimal distanceKm) {
		return (root, query, cb) -> distanceKm == null ? null
				: cb.lessThanOrEqualTo(root.get("distanceKm"), distanceKm);
	}
}
