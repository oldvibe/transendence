package ma.wcupatlas.modules.restaurants.service;

import java.util.Collections;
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
import ma.wcupatlas.modules.restaurants.mapper.RestaurantMapper;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
	 * GET /api/v1/restaurants?cityId=&cuisine=&priceRange=&minRating=
	 * All filters optional; unknown cityId → 404 (not an empty page). minRating
	 * range and priceRange whitelist validated in {@link RestaurantQuery#of}
	 * → 400 on violation.
	 */
	public PageResponse<RestaurantDto> list(RestaurantQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<ma.wcupatlas.modules.restaurants.entity.Restaurant> restaurants = restaurantRepository.findAll(RestaurantSpecifications.of(query), pageable);
		Map<UUID, CatalogTranslation> restaurantTranslations = catalogLocalizationService.forResources(
				TranslatableResource.RESTAURANT, restaurants.getContent().stream().map(ma.wcupatlas.modules.restaurants.entity.Restaurant::getId).toList(), language);
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, restaurants.getContent().stream().map(restaurant -> restaurant.getCity().getId()).toList(), language);
		Page<RestaurantDto> page = restaurants.map(restaurant -> RestaurantMapper.toDto(restaurant,
				restaurantTranslations.get(restaurant.getId()), cityTranslations.get(restaurant.getCity().getId())));
		return PageResponse.from(page);
	}

	/** GET /api/v1/restaurants/{restaurantId} — unknown id → 404 via shared handler. */
	public RestaurantDetailDto get(UUID restaurantId, String language) {
		return restaurantRepository.findById(restaurantId)
				.map(restaurant -> RestaurantMapper.toDetailDto(restaurant,
						catalogLocalizationService.forResources(TranslatableResource.RESTAURANT, Collections.singletonList(restaurant.getId()), language).get(restaurant.getId()),
						catalogLocalizationService.forResources(TranslatableResource.CITY, Collections.singletonList(restaurant.getCity().getId()), language).get(restaurant.getCity().getId())))
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
	}
}
