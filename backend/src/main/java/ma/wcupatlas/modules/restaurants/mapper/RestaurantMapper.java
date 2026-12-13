package ma.wcupatlas.modules.restaurants.mapper;

import ma.wcupatlas.modules.restaurants.dto.RestaurantDetailDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDto;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Restaurant entity → DTO. Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3). Enum values go over the wire as stable API codes.
 */
public final class RestaurantMapper {

	private RestaurantMapper() {
	}

	/** List item with the translated name; {@code translation} may be null. */
	public static RestaurantDto toDto(Restaurant restaurant, CatalogTranslation translation) {
		return new RestaurantDto(restaurant.getId(), restaurant.getCity().getId(), name(translation, restaurant.getName()),
				restaurant.getCuisine().name(), restaurant.getPriceRange().name(), restaurant.getRatingAvg(),
				restaurant.getRatingCount(), restaurant.getAddress(), restaurant.getLatitude(), restaurant.getLongitude(),
				restaurant.getDistanceKm(), restaurant.getImageUrl());
	}

	/** Detail view: the list fields plus the translated description. */
	public static RestaurantDetailDto toDetailDto(Restaurant restaurant, CatalogTranslation translation) {
		return new RestaurantDetailDto(restaurant.getId(), restaurant.getCity().getId(), name(translation, restaurant.getName()),
				restaurant.getCuisine().name(), restaurant.getPriceRange().name(), restaurant.getRatingAvg(),
				restaurant.getRatingCount(), restaurant.getAddress(), restaurant.getLatitude(), restaurant.getLongitude(),
				restaurant.getDistanceKm(), restaurant.getImageUrl(), description(translation, restaurant.getDescription()));
	}

	/** Translated name or the English fallback; {@code translation} may be null. */
	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	/** Translated description or the English fallback; {@code translation} may be null. */
	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}

}
