package ma.wcupatlas.modules.transport.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.mapper.TransportOptionMapper;
import ma.wcupatlas.modules.transport.repository.TransportOptionRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transport list service — T6.2. List-only per contract (no detail endpoint,
 * no paging): returns all matching rows, city name ascending for a stable
 * browsing order.
 */
@Service
@Transactional(readOnly = true)
public class TransportOptionService {

	private final TransportOptionRepository transportOptionRepository;
	private final CityRepository cityRepository;
	private final CatalogLocalizationService catalogLocalizationService;

	public TransportOptionService(TransportOptionRepository transportOptionRepository,
			CityRepository cityRepository, CatalogLocalizationService catalogLocalizationService) {
		this.transportOptionRepository = transportOptionRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/transport?cityId=&mode= → 200 List&lt;TransportOptionDto&gt;.
	 * Both filters optional; unknown cityId → 404 (not an empty list); unknown
	 * mode → 400 via {@link TransportQuery.ModeParam#toEnum}.
	 */
	public List<TransportOptionDto> list(TransportQuery query, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		// Sort by city NAME (not the city_id FK) so cross-city order is stable.
		List<ma.wcupatlas.modules.transport.entity.TransportOption> options = transportOptionRepository
				.findAll(TransportSpecifications.of(query), Sort.by(Sort.Direction.ASC, "city.name", "name"))
				;
		Map<UUID, CatalogTranslation> optionTranslations = catalogLocalizationService.forResources(
				TranslatableResource.TRANSPORT, options.stream().map(ma.wcupatlas.modules.transport.entity.TransportOption::getId).toList(), language);
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, options.stream().map(option -> option.getCity().getId()).toList(), language);
		return options.stream()
				.map(option -> TransportOptionMapper.toDto(option,
						optionTranslations.get(option.getId()), cityTranslations.get(option.getCity().getId())))
				.toList();
	}
}
