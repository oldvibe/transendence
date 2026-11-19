package ma.wcupatlas.modules.matches.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.matches.dto.MatchDetailDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.mapper.MatchMapper;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MatchService {

	private final MatchRepository matchRepository;
	private final CityRepository cityRepository;
	private final CatalogLocalizationService catalogLocalizationService;

	public MatchService(MatchRepository matchRepository, CityRepository cityRepository,
			CatalogLocalizationService catalogLocalizationService) {
		this.matchRepository = matchRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/matches?cityId=&dateFrom=&dateTo=&page=&size=
	 * All filters optional; cityId validated to return 404 (not empty page)
	 * for an unknown city, matching the contract's "unknown id → 404".
	 */
	public PageResponse<MatchDto> list(UUID cityId, java.time.Instant dateFrom, java.time.Instant dateToExclusive,
			Pageable pageable, String language) {
		if (cityId != null && !cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<ma.wcupatlas.modules.matches.entity.Match> matches = matchRepository.findAll(MatchSpecifications.of(cityId, dateFrom, dateToExclusive), pageable);
		Page<MatchDto> page = localize(matches, language);
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId}/matches — 404 when the city doesn't exist. */
	public PageResponse<MatchDto> listByCity(UUID cityId, Pageable pageable, String language) {
		if (!cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<MatchDto> page = localize(matchRepository.findByCityId(cityId, pageable), language);
		return PageResponse.from(page);
	}

	/** GET /api/v1/matches/{matchId} — unknown id → 404 via shared handler. */
	public MatchDetailDto get(UUID matchId, String language) {
		return matchRepository.findById(matchId)
				.map(match -> MatchMapper.toDetailDto(match, catalogLocalizationService.forResources(
						TranslatableResource.CITY, Collections.singletonList(match.getCity().getId()), language).get(match.getCity().getId())))
				.orElseThrow(() -> new ResourceNotFoundException("Match", matchId));
	}

	private Page<MatchDto> localize(Page<ma.wcupatlas.modules.matches.entity.Match> matches, String language) {
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, matches.getContent().stream().map(match -> match.getCity().getId()).toList(), language);
		return matches.map(match -> MatchMapper.toDto(match, cityTranslations.get(match.getCity().getId())));
	}
}
