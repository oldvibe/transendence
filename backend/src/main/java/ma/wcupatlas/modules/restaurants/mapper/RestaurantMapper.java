package ma.wcupatlas.modules.restaurants.mapper;

import ma.wcupatlas.modules.restaurants.dto.RestaurantDetailDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDto;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;

/**
 * Restaurant entity → DTO. Runs inside the service transaction: city is a
 * LAZY ManyToOne (rule 3) and is flattened to id + name. Enum goes over the
 * wire as its STRING name (BUDGET/MID/PREMIUM).
 */
public final class RestaurantMapper {

	private RestaurantMapper() {
	}

	public static RestaurantDto toDto(Restaurant restaurant) {
		return new RestaurantDto(restaurant.getId(), restaurant.getName(), restaurant.getCuisine(),
				restaurant.getPriceRange().name(), restaurant.getRatingAvg(), restaurant.getDistanceKm(),
				restaurant.getLatitude(), restaurant.getLongitude(), restaurant.getCity().getId(),
				restaurant.getCity().getName());
	}

	public static RestaurantDetailDto toDetailDto(Restaurant restaurant) {
		return new RestaurantDetailDto(restaurant.getId(), restaurant.getName(), restaurant.getDescription(),
				restaurant.getImageUrl(), restaurant.getCuisine(), restaurant.getPriceRange().name(),
				restaurant.getRatingAvg(), restaurant.getDistanceKm(), restaurant.getLatitude(),
				restaurant.getLongitude(), restaurant.getCity().getId(), restaurant.getCity().getName());
	}
}
