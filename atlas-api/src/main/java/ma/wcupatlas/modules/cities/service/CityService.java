package ma.wcupatlas.modules.cities.service;

import java.util.UUID;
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

	public CityService(CityRepository cityRepository) {
		this.cityRepository = cityRepository;
	}

	/** GET /api/v1/cities — paginated, frozen PageResponse shape. */
	public PageResponse<CityDto> list(Pageable pageable) {
		Page<CityDto> page = cityRepository.findAll(pageable).map(CityMapper::toDto);
		return PageResponse.from(page);
	}

	/** GET /api/v1/cities/{cityId} — unknown id → 404 via shared handler. */
	public CityDetailDto get(UUID cityId) {
		return cityRepository.findById(cityId)
				.map(CityMapper::toDetailDto)
				.orElseThrow(() -> new ResourceNotFoundException("City", cityId));
	}
}
