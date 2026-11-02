package ma.wcupatlas.modules.places.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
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
	private final CatalogLocalizationService catalogLocalizationService;

	public PlaceService(PlaceRepository placeRepository, CityRepository cityRepository,
			CatalogLocalizationService catalogLocalizationService) {
		this.placeRepository = placeRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/places?cityId=&type= → 200 List&lt;PlaceDto&gt;. Both filters
	 * optional; unknown cityId → 404 (not an empty list); unknown type → 400
	 * via {@link PlaceQuery.TypeParam#toEnum}.
	 */
	public List<PlaceDto> list(PlaceQuery query, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		// Sort by city NAME (not the city_id FK) so cross-city order is stable.
		List<ma.wcupatlas.modules.places.entity.Place> places = placeRepository
				.findAll(PlaceSpecifications.of(query), Sort.by(Sort.Direction.ASC, "city.name", "name"));
		Map<UUID, CatalogTranslation> placeTranslations = catalogLocalizationService.forResources(
				TranslatableResource.PLACE, places.stream().map(ma.wcupatlas.modules.places.entity.Place::getId).toList(), language);
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, places.stream().map(place -> place.getCity().getId()).toList(), language);
		return places.stream()
				.map(place -> PlaceMapper.toDto(place, placeTranslations.get(place.getId()), cityTranslations.get(place.getCity().getId())))
				.toList();
	}

	/** GET /api/v1/places/{placeId} — unknown id → 404 via shared handler. */
	public PlaceDetailDto get(UUID placeId, String language) {
		return placeRepository.findById(placeId)
				.map(place -> PlaceMapper.toDetailDto(place,
						catalogLocalizationService.forResources(TranslatableResource.PLACE, Collections.singletonList(place.getId()), language).get(place.getId()),
						catalogLocalizationService.forResources(TranslatableResource.CITY, Collections.singletonList(place.getCity().getId()), language).get(place.getCity().getId())))
				.orElseThrow(() -> new ResourceNotFoundException("Place", placeId));
	}
}
