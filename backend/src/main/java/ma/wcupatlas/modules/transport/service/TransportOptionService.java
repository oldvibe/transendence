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
import ma.wcupatlas.modules.transport.entity.TransportOption;
import ma.wcupatlas.modules.transport.mapper.TransportOptionMapper;
import ma.wcupatlas.modules.transport.repository.TransportOptionRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.shared.dto.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transport list service — T6.2. List-only (no detail endpoint); results are
 * paginated and sorted as requested, with names in the requested language.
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
	 * GET /api/v1/transport?cityId=&mode= → 200 PageResponse&lt;TransportOptionDto&gt;.
	 * Both filters optional; unknown cityId → 404 (not an empty list); unknown
	 * mode → 400 via {@link TransportQuery.ModeParam#toEnum}.
	 */
	public PageResponse<TransportOptionDto> list(TransportQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<TransportOption> options = transportOptionRepository.findAll(TransportSpecifications.of(query),
				WebPageables.withStableOrder(pageable));
		List<UUID> optionIds = options.getContent().stream().map(TransportOption::getId).toList();
		Map<UUID, CatalogTranslation> optionTranslations = catalogLocalizationService.forResources(
				TranslatableResource.TRANSPORT, optionIds, language);
		return PageResponse.from(options.map(option -> TransportOptionMapper.toDto(option, optionTranslations.get(option.getId()))));
	}
}
