package ma.wcupatlas.modules.restaurants.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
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
import ma.wcupatlas.shared.persistence.LikePatterns;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the WHERE clause of the restaurant list.
 *
 * <p>Each small method is one SQL condition, and {@link #of} joins them with
 * AND. A method returns null when its filter was not sent, and Spring Data then
 * leaves the condition out. Without this, every combination of filters would
 * need its own repository method.
 *
 * <p>Values are sent as bound parameters and never pasted into the SQL text, so
 * a filter cannot be used for SQL injection.
 */
public final class RestaurantSpecifications {

	private RestaurantSpecifications() {
	}

	/** Shorter version used by the tests: searches the English names only. */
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
	 * The name contains the search text, in upper or lower case. French and
	 * Arabic visitors can search with the translated name or the English one.
	 *
	 * <p>In SQL, {@code %} and {@code _} mean "any text" and "any character".
	 * They are escaped, so a visitor who types them searches for that character.
	 */
	private static Specification<Restaurant> nameContains(String search, String language) {
		return (root, query, cb) -> {
			if (search == null) {
				return null;
			}
			String pattern = "%" + LikePatterns.escape(search.toLowerCase(Locale.ROOT)) + "%";
			Predicate englishNameMatches = cb.like(cb.lower(root.get("name")), pattern, LikePatterns.ESCAPE);
			if (CatalogLocalizationService.DEFAULT_LANGUAGE.equals(language)) {
				return englishNameMatches;
			}
			Predicate translatedNameMatches = translatedNameMatches(root, query, cb, pattern, language);
			return cb.or(englishNameMatches, translatedNameMatches);
		};
	}

	/**
	 * True when the restaurant has a translation whose name matches:
	 * <pre>
	 * EXISTS (SELECT t.resource_id FROM catalog_translations t
	 *         WHERE t.resource_id = restaurant.id AND t.resource_type = 'RESTAURANT'
	 *           AND t.language = :language AND lower(t.name) LIKE :pattern)
	 * </pre>
	 * EXISTS and not a JOIN, because translations are linked by type and id, not
	 * by a JPA relationship, and EXISTS never returns the same restaurant twice.
	 */
	private static Predicate translatedNameMatches(Root<Restaurant> restaurant, CriteriaQuery<?> query,
			CriteriaBuilder cb, String pattern, String language) {
		Subquery<UUID> subquery = query.subquery(UUID.class);
		Root<CatalogTranslation> translation = subquery.from(CatalogTranslation.class);
		subquery.select(translation.get("resourceId")).where(
				cb.equal(translation.get("resourceId"), restaurant.get("id")),
				cb.equal(translation.get("resourceType"), TranslatableResource.RESTAURANT),
				cb.equal(translation.get("language"), language),
				cb.like(cb.lower(translation.get("name")), pattern, LikePatterns.ESCAPE));
		return cb.exists(subquery);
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
