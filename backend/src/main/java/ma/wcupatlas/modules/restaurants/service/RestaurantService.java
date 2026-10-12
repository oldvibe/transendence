package ma.wcupatlas.modules.restaurants.service;

import java.util.UUID;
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

	public RestaurantService(RestaurantRepository restaurantRepository, CityRepository cityRepository) {
		this.restaurantRepository = restaurantRepository;
		this.cityRepository = cityRepository;
	}

	/**
	 * GET /api/v1/restaurants?cityId=&cuisine=&priceRange=&minRating=
	 * All filters optional; unknown cityId → 404 (not an empty page). minRating
	 * range and priceRange whitelist validated in {@link RestaurantQuery#of}
	 * → 400 on violation.
	 */
	public PageResponse<RestaurantDto> list(RestaurantQuery query, Pageable pageable) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<RestaurantDto> page = restaurantRepository.findAll(RestaurantSpecifications.of(query), pageable)
				.map(RestaurantMapper::toDto);
		return PageResponse.from(page);
	}

	/** GET /api/v1/restaurants/{restaurantId} — unknown id → 404 via shared handler. */
	public RestaurantDetailDto get(UUID restaurantId) {
		return restaurantRepository.findById(restaurantId)
				.map(RestaurantMapper::toDetailDto)
				.orElseThrow(() -> new ResourceNotFoundException("Restaurant", restaurantId));
	}
}
