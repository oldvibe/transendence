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
	private final CatalogLocalizationService catalogLocalizationService;

	public CityService(CityRepository cityRepository, CatalogLocalizationService catalogLocalizationService) {
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/** GET /api/v1/cities — paginated, frozen PageResponse shape. */
	public PageResponse<CityDto> list(Pageable pageable, String language) {
		Page<ma.wcupatlas.modules.cities.entity.City> cities = cityRepository.findAll(pageable);
		Map<UUID, CatalogTranslation> translations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, cities.getContent().stream().map(ma.wcupatlas.modules.cities.entity.City::getId).toList(), language);
		Page<CityDto> page = cities.map(city -> CityMapper.toDto(city, translations.get(city.getId())));
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId} — unknown id → 404 via shared handler. */
	public CityDetailDto get(UUID cityId, String language) {
		return cityRepository.findById(cityId)
				.map(city -> CityMapper.toDetailDto(city, catalogLocalizationService.forResources(
						TranslatableResource.CITY, List.of(city.getId()), language).get(city.getId())))
				.orElseThrow(() -> new ResourceNotFoundException("City", cityId));
	}
}
