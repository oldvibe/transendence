package ma.wcupatlas.modules.restaurants.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDetailDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.mapper.RestaurantMapper;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only restaurant search and detail, with names/descriptions in the requested language. */
@Service
@Transactional(readOnly = true)
public class RestaurantService {

	private final RestaurantRepository restaurantRepository;
	private final CityRepository cityRepository;
	private final CatalogLocalizationService catalogLocalizationService;

	public RestaurantService(RestaurantRepository restaurantRepository, CityRepository cityRepository,
			CatalogLocalizationService catalogLocalizationService) {
		this.restaurantRepository = restaurantRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/restaurants with the optional filters of {@link RestaurantQuery}.
	 *
	 * <p>An unknown city answers 404. An empty page would look like a city without
	 * restaurants. The name search also finds names in the requested language.
	 */
	public PageResponse<RestaurantDto> list(RestaurantQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<Restaurant> restaurants = restaurantRepository.findAll(
				RestaurantSpecifications.of(query, language), WebPageables.withStableOrder(pageable));
		// One query for the translations of the whole page, instead of one query per row.
		List<UUID> restaurantIds = restaurants.getContent().stream().map(Restaurant::getId).toList();
		Map<UUID, CatalogTranslation> restaurantTranslations = catalogLocalizationService.forResources(
				TranslatableResource.RESTAURANT, restaurantIds, language);
		Page<RestaurantDto> page = restaurants.map(restaurant -> RestaurantMapper.toDto(restaurant,
				restaurantTranslations.get(restaurant.getId())));
		return PageResponse.from(page);
	}

	/** GET /api/v1/restaurants/{restaurantId} — unknown id → 404 via the shared handler. */
	public RestaurantDetailDto get(UUID restaurantId, String language) {
		Restaurant restaurant = restaurantRepository.findById(restaurantId)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
		CatalogTranslation translation = catalogLocalizationService.forResource(
				TranslatableResource.RESTAURANT, restaurantId, language);
		return RestaurantMapper.toDetailDto(restaurant, translation);
	}
}
