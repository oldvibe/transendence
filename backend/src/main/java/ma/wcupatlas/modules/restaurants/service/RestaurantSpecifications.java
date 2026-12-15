package ma.wcupatlas.modules.restaurants.service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.Cuisine;
import ma.wcupatlas.modules.restaurants.entity.PriceRange;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import org.springframework.data.jpa.domain.Specification;

/**
 * Restaurant filter specifications — T6.1. Every filter is optional: null = no
 * predicate, so "no filters" returns the full paginated list. minRating is
 * inclusive; cuisine and priceRange are exact enum matches; the name search
 * is a case-insensitive literal substring match. Same
 * pattern as {@link ma.wcupatlas.modules.hotels.service.HotelSpecifications}.
 */
public final class RestaurantSpecifications {

	/** Escape character declared on every LIKE predicate built here. */
	private static final char LIKE_ESCAPE = '\\';

	private RestaurantSpecifications() {
	}

	/** English-only variant (name search ignores translations). */
	public static Specification<Restaurant> of(RestaurantQuery q) {
		return of(q, CatalogLocalizationService.DEFAULT_LANGUAGE);
	}

	/** AND of every filter in the (already validated) query; null fields add no predicate. */
	public static Specification<Restaurant> of(RestaurantQuery q, String language) {
		return isListed()
				.and(hasCity(q.cityId()))
				.and(hasCuisine(q.cuisine() == null ? null : q.cuisine().toEnum()))
				.and(hasPriceRange(q.priceRange() == null ? null : q.priceRange().toEnum()))
				.and(ratingAtLeast(q.minRating()))
				.and(distanceToStadiumAtMost(q.maxDistanceToStadiumKm()))
				.and(nameContains(q.search(), language));
	}

	/**
	 * Case-insensitive substring match on the English name, or (for fr/ar) on
	 * the restaurant's translated name through an EXISTS subquery. LIKE
	 * wildcards typed by the user ({@code %}, {@code _}, {@code \}) are escaped
	 * so they match literally.
	 */
	private static Specification<Restaurant> nameContains(String search, String language) {
		return (root, query, cb) -> {
			if (search == null) {
				return null;
			}
			String pattern = "%" + escapeLike(search.toLowerCase(Locale.ROOT)) + "%";
			var original = cb.like(cb.lower(root.get("name")), pattern, LIKE_ESCAPE);
			if (CatalogLocalizationService.DEFAULT_LANGUAGE.equals(language)) {
				return original;
			}
			var translated = query.subquery(UUID.class);
			var translation = translated.from(CatalogTranslation.class);
			translated.select(translation.get("resourceId")).where(
					cb.equal(translation.get("resourceId"), root.get("id")),
					cb.equal(translation.get("resourceType"), TranslatableResource.RESTAURANT),
					cb.equal(translation.get("language"), language),
					cb.like(cb.lower(translation.get("name")), pattern, LIKE_ESCAPE));
			return cb.or(original, cb.exists(translated));
		};
	}

	/** Escapes the LIKE escape character first, then the {@code %} and {@code _} wildcards. */
	private static String escapeLike(String text) {
		return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
	}

	/** Only rows that were verified; see {@link ma.wcupatlas.modules.catalog.entity.CatalogItem}. */
	private static Specification<Restaurant> isListed() {
		return (root, query, cb) -> cb.isTrue(root.get("listed"));
	}

	/** Restaurants in the given city. */
	private static Specification<Restaurant> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	/** Restaurants of one cuisine code. */
	private static Specification<Restaurant> hasCuisine(Cuisine cuisine) {
		return (root, query, cb) -> cuisine == null ? null : cb.equal(root.get("cuisine"), cuisine);
	}

	/** Restaurants of one price range. */
	private static Specification<Restaurant> hasPriceRange(PriceRange priceRange) {
		return (root, query, cb) -> priceRange == null ? null : cb.equal(root.get("priceRange"), priceRange);
	}

	/** Average rating ≥ minRating; unrated restaurants never match. */
	private static Specification<Restaurant> ratingAtLeast(BigDecimal minRating) {
		return (root, query, cb) -> minRating == null ? null
				: cb.greaterThanOrEqualTo(root.get("ratingAvg"), minRating);
	}

	/** Straight-line distance to the city's primary stadium ≤ the limit (km). */
	private static Specification<Restaurant> distanceToStadiumAtMost(BigDecimal distanceKm) {
		return (root, query, cb) -> distanceKm == null ? null
				: cb.lessThanOrEqualTo(root.get("distanceKm"), distanceKm);
	}
}
