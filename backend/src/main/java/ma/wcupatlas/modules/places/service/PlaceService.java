package ma.wcupatlas.modules.places.service;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.mapper.PlaceMapper;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Place service — T6.3. List is unpaginated per the frozen contract; detail
 * 404s via the shared handler.
 */
@Service
@Transactional(readOnly = true)
public class PlaceService {

	private final PlaceRepository placeRepository;
	private final CityRepository cityRepository;

	public PlaceService(PlaceRepository placeRepository, CityRepository cityRepository) {
		this.placeRepository = placeRepository;
		this.cityRepository = cityRepository;
	}

	/**
	 * GET /api/v1/places?cityId=&type= → 200 List&lt;PlaceDto&gt;. Both filters
	 * optional; unknown cityId → 404 (not an empty list); unknown type → 400
	 * via {@link PlaceQuery.TypeParam#toEnum}.
	 */
	public List<PlaceDto> list(PlaceQuery query) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		// Sort by city NAME (not the city_id FK) so cross-city order is stable.
		return placeRepository.findAll(PlaceSpecifications.of(query), Sort.by(Sort.Direction.ASC, "city.name", "name"))
				.stream()
				.map(PlaceMapper::toDto)
				.toList();
	}

	/** GET /api/v1/places/{placeId} — unknown id → 404 via shared handler. */
	public PlaceDetailDto get(UUID placeId) {
		return placeRepository.findById(placeId)
				.map(PlaceMapper::toDetailDto)
				.orElseThrow(() -> new ResourceNotFoundException("Place", placeId));
	}
}
