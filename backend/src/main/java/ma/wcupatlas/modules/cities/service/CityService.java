package ma.wcupatlas.modules.cities.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.mapper.CityMapper;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only host city catalog: pages of cities and city detail, each with its
 * number of scheduled matches and names in the requested language.
 */
@Service
@Transactional(readOnly = true)
public class CityService {

	private final CityRepository cityRepository;
	private final MatchRepository matchRepository;
	private final CatalogLocalizationService catalogLocalizationService;

	public CityService(CityRepository cityRepository, MatchRepository matchRepository,
			CatalogLocalizationService catalogLocalizationService) {
		this.cityRepository = cityRepository;
		this.matchRepository = matchRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/cities — one page of cities in the frozen PageResponse shape.
	 * Translations and match counts are loaded with one batch query each.
	 */
	public PageResponse<CityDto> list(Pageable pageable, String language) {
		Page<City> cities = cityRepository.findAll(WebPageables.withStableOrder(pageable));
		List<UUID> cityIds = cities.getContent().stream().map(City::getId).toList();
		Map<UUID, CatalogTranslation> translations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, cityIds, language);
		Map<UUID, Long> matchCounts = matchCounts(cityIds);
		Page<CityDto> page = cities.map(city -> CityMapper.toDto(city, translations.get(city.getId()),
				matchCounts.getOrDefault(city.getId(), 0L)));
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId} — unknown id → 404 via the shared handler. */
	public CityDetailDto get(UUID cityId, String language) {
		City city = cityRepository.findById(cityId)
				.orElseThrow(() -> new ResourceNotFoundException("City", cityId));
		List<UUID> cityIds = List.of(cityId);
		CatalogTranslation translation = catalogLocalizationService
				.forResources(TranslatableResource.CITY, cityIds, language).get(cityId);
		long matchCount = matchCounts(cityIds).getOrDefault(cityId, 0L);
		return CityMapper.toDetailDto(city, translation, matchCount);
	}

	/** Number of matches per city id; cities without matches are absent from the map. */
	private Map<UUID, Long> matchCounts(List<UUID> cityIds) {
		if (cityIds.isEmpty()) {
			return Map.of();
		}
		return matchRepository.countByCityIdIn(cityIds).stream()
				.collect(Collectors.toMap(MatchRepository.CityMatchCount::getCityId,
						MatchRepository.CityMatchCount::getMatchCount));
	}
}
