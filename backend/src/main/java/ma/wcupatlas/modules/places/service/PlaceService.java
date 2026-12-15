package ma.wcupatlas.modules.places.service;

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
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.mapper.PlaceMapper;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.shared.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Place service — T6.3. Paginated list and detail (404 via the shared
 * handler), with names/descriptions in the requested language.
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
	 * GET /api/v1/places?cityId=&type= → 200 PageResponse&lt;PlaceDto&gt;. Both filters
	 * optional; unknown cityId → 404 (not an empty list); unknown type → 400
	 * via {@link PlaceQuery.TypeParam#toEnum}.
	 */
	public PageResponse<PlaceDto> list(PlaceQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<Place> places = placeRepository.findAll(PlaceSpecifications.of(query),
				WebPageables.withStableOrder(pageable));
		List<UUID> placeIds = places.getContent().stream().map(Place::getId).toList();
		Map<UUID, CatalogTranslation> placeTranslations = catalogLocalizationService.forResources(
				TranslatableResource.PLACE, placeIds, language);
		return PageResponse.from(places.map(place -> PlaceMapper.toDto(place, placeTranslations.get(place.getId()))));
	}

	/** GET /api/v1/places/{placeId} — unknown id → 404 via the shared handler. */
	public PlaceDetailDto get(UUID placeId, String language) {
		Place place = placeRepository.findById(placeId)
				.orElseThrow(() -> new ResourceNotFoundException("Place", placeId));
		CatalogTranslation translation = catalogLocalizationService
				.forResources(TranslatableResource.PLACE, List.of(placeId), language).get(placeId);
		return PlaceMapper.toDetailDto(place, translation);
	}
}
