package ma.wcupatlas.modules.cities.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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

	public CityDetailDto get(UUID cityId, String language) {
		City city = cityRepository.findById(cityId)
				.orElseThrow(() -> new ResourceNotFoundException("City", cityId));
		CatalogTranslation translation = catalogLocalizationService.forResource(
				TranslatableResource.CITY, cityId, language);
		long matchCount = matchCounts(List.of(cityId)).getOrDefault(cityId, 0L);
		return CityMapper.toDetailDto(city, translation, matchCount);
	}

	private Map<UUID, Long> matchCounts(List<UUID> cityIds) {
		if (cityIds.isEmpty()) {
			return Map.of();
		}
		Map<UUID, Long> matchCounts = new HashMap<>();
		for (MatchRepository.CityMatchCount count : matchRepository.countByCityIdIn(cityIds)) {
			matchCounts.put(count.getCityId(), count.getMatchCount());
		}
		return matchCounts;
	}
}
