package ma.wcupatlas.modules.hotels.service;

import java.math.BigDecimal;
import java.util.UUID;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the WHERE clause of the hotel list: one method per condition, joined
 * with AND. A filter that was not sent returns null, which adds no condition.
 *
 * <p>Minimum and maximum values are included: a hotel at exactly 500 MAD
 * matches {@code minPrice=500} and {@code maxPrice=500}.
 *
 * <p>In SQL, comparing with an unknown (null) value is never true. A hotel
 * without a price is therefore left out as soon as a price filter is used.
 */
public final class HotelSpecifications {

	private HotelSpecifications() {
	}

	/** AND of every filter in the (already validated) query; null fields add no predicate. */
	public static Specification<Hotel> of(HotelQuery q) {
		return isListed()
				.and(hasCity(q.cityId()))
				.and(priceAtLeast(q.minPrice()))
				.and(priceAtMost(q.maxPrice()))
				.and(starsAtLeast(q.minStars()))
				.and(ratingAtLeast(q.minRating()))
				.and(distanceToStadiumAtMost(q.maxDistanceToStadiumKm()))
				.and(distanceToTransportAtMost(q.maxDistanceToTransportKm()))
				.and(hasType(q.type() == null ? null : q.type().toEnum()));
	}

	/** Only rows that were verified; see {@link ma.wcupatlas.modules.catalog.entity.CatalogItem}. */
	private static Specification<Hotel> isListed() {
		return (root, query, cb) -> cb.isTrue(root.get("listed"));
	}

	/** Hotels in the given city. */
	private static Specification<Hotel> hasCity(UUID cityId) {
		return (root, query, cb) -> cityId == null ? null : cb.equal(root.get("city").get("id"), cityId);
	}

	/** Price per night ≥ minPrice (MAD). */
	private static Specification<Hotel> priceAtLeast(BigDecimal minPrice) {
		return (root, query, cb) -> minPrice == null ? null
				: cb.greaterThanOrEqualTo(root.get("pricePerNight"), minPrice);
	}

	/** Price per night ≤ maxPrice (MAD). */
	private static Specification<Hotel> priceAtMost(BigDecimal maxPrice) {
		return (root, query, cb) -> maxPrice == null ? null
				: cb.lessThanOrEqualTo(root.get("pricePerNight"), maxPrice);
	}

	/** Stars ≥ minStars; unrated hotels (null stars) never match. */
	private static Specification<Hotel> starsAtLeast(Integer minStars) {
		return (root, query, cb) -> minStars == null ? null
				: cb.greaterThanOrEqualTo(root.get("stars"), minStars);
	}

	/** Average rating ≥ minRating; unrated hotels never match. */
	private static Specification<Hotel> ratingAtLeast(BigDecimal minRating) {
		return (root, query, cb) -> minRating == null ? null
				: cb.greaterThanOrEqualTo(root.get("ratingAvg"), minRating);
	}

	/** Straight-line distance to the city's primary stadium ≤ the limit (km). */
	private static Specification<Hotel> distanceToStadiumAtMost(BigDecimal distanceKm) {
		return (root, query, cb) -> distanceKm == null ? null
				: cb.lessThanOrEqualTo(root.get("distanceKm"), distanceKm);
	}

	/** Distance to the nearest transport option ≤ the limit (km); hotels without the value never match. */
	private static Specification<Hotel> distanceToTransportAtMost(BigDecimal distanceKm) {
		return (root, query, cb) -> distanceKm == null ? null
				: cb.lessThanOrEqualTo(root.get("distanceToTransportKm"), distanceKm);
	}

	/** Hotels of one accommodation type. */
	private static Specification<Hotel> hasType(HotelType type) {
		return (root, query, cb) -> type == null ? null : cb.equal(root.get("type"), type);
	}
}
