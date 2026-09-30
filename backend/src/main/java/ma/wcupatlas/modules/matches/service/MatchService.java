package ma.wcupatlas.modules.matches.service;

import java.util.UUID;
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

	public MatchService(MatchRepository matchRepository, CityRepository cityRepository) {
		this.matchRepository = matchRepository;
		this.cityRepository = cityRepository;
	}

	/**
	 * GET /api/v1/matches?cityId=&dateFrom=&dateTo=&page=&size=
	 * All filters optional; cityId validated to return 404 (not empty page)
	 * for an unknown city, matching the contract's "unknown id → 404".
	 */
	public PageResponse<MatchDto> list(UUID cityId, java.time.Instant dateFrom, java.time.Instant dateTo,
			Pageable pageable) {
		if (cityId != null && !cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<MatchDto> page = matchRepository.findAll(MatchSpecifications.of(cityId, dateFrom, dateTo), pageable)
				.map(MatchMapper::toDto);
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId}/matches — 404 when the city doesn't exist. */
	public PageResponse<MatchDto> listByCity(UUID cityId, Pageable pageable) {
		if (!cityRepository.existsById(cityId)) {
			throw new ResourceNotFoundException("City", cityId);
		}
		Page<MatchDto> page = matchRepository.findByCityId(cityId, pageable).map(MatchMapper::toDto);
		return PageResponse.from(page);
	}

	/** GET /api/v1/matches/{matchId} — unknown id → 404 via shared handler. */
	public MatchDetailDto get(UUID matchId) {
		return matchRepository.findById(matchId)
				.map(MatchMapper::toDetailDto)
				.orElseThrow(() -> new ResourceNotFoundException("Match", matchId));
	}
}
