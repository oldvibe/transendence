package ma.wcupatlas.modules.cities.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.mapper.CityMapper;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

	/** GET /api/v1/cities — paginated, frozen PageResponse shape. */
	public PageResponse<CityDto> list(Pageable pageable, String language) {
		Page<ma.wcupatlas.modules.cities.entity.City> cities = cityRepository.findAll(pageable);
		Map<UUID, CatalogTranslation> translations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, cities.getContent().stream().map(ma.wcupatlas.modules.cities.entity.City::getId).toList(), language);
		Map<UUID, Long> matchCounts = matchCounts(cities.getContent().stream()
				.map(ma.wcupatlas.modules.cities.entity.City::getId).toList());
		Page<CityDto> page = cities.map(city -> CityMapper.toDto(city, translations.get(city.getId()),
				matchCounts.getOrDefault(city.getId(), 0L)));
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId} — unknown id → 404 via shared handler. */
	public CityDetailDto get(UUID cityId, String language) {
		return cityRepository.findById(cityId)
				.map(city -> CityMapper.toDetailDto(city, catalogLocalizationService.forResources(
						TranslatableResource.CITY, List.of(city.getId()), language).get(city.getId()),
						matchCounts(List.of(city.getId())).getOrDefault(city.getId(), 0L)))
				.orElseThrow(() -> new ResourceNotFoundException("City", cityId));
	}

	private Map<UUID, Long> matchCounts(List<UUID> cityIds) {
		if (cityIds.isEmpty()) {
			return Map.of();
		}
		return matchRepository.countByCityIdIn(cityIds).stream()
				.collect(java.util.stream.Collectors.toMap(MatchRepository.CityMatchCount::getCityId,
						MatchRepository.CityMatchCount::getMatchCount));
	}
}
