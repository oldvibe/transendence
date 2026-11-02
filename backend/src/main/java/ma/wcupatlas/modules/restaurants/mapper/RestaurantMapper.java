package ma.wcupatlas.modules.restaurants.mapper;

import ma.wcupatlas.modules.restaurants.dto.RestaurantDetailDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDto;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;

/**
 * Restaurant entity → DTO. Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3) and is flattened to id + name. Enum goes over the
 * wire as its STRING name (BUDGET/MID/PREMIUM).
 */
public final class RestaurantMapper {

	private RestaurantMapper() {
	}

	public static RestaurantDto toDto(Restaurant restaurant, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new RestaurantDto(restaurant.getId(), name(translation, restaurant.getName()), cuisine(translation, restaurant.getCuisine()),
				restaurant.getPriceRange().name(), restaurant.getRatingAvg(), restaurant.getDistanceKm(),
				restaurant.getLatitude(), restaurant.getLongitude(), restaurant.getCity().getId(),
				name(cityTranslation, restaurant.getCity().getName()));
	}

	public static RestaurantDetailDto toDetailDto(Restaurant restaurant, CatalogTranslation translation, CatalogTranslation cityTranslation) {
		return new RestaurantDetailDto(restaurant.getId(), name(translation, restaurant.getName()), description(translation, restaurant.getDescription()),
				restaurant.getImageUrl(), cuisine(translation, restaurant.getCuisine()), restaurant.getPriceRange().name(),
				restaurant.getRatingAvg(), restaurant.getDistanceKm(), restaurant.getLatitude(),
				restaurant.getLongitude(), restaurant.getCity().getId(), name(cityTranslation, restaurant.getCity().getName()));
	}

	private static String name(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.nameOr(fallback);
	}

	private static String description(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.descriptionOr(fallback);
	}

	private static String cuisine(CatalogTranslation translation, String fallback) {
		return translation == null ? fallback : translation.cuisineOr(fallback);
	}
}
