package ma.wcupatlas.modules.hotels.service;

import java.util.UUID;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.mapper.HotelMapper;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class HotelService {

	private final HotelRepository hotelRepository;
	private final CityRepository cityRepository;

	public HotelService(HotelRepository hotelRepository, CityRepository cityRepository) {
		this.hotelRepository = hotelRepository;
		this.cityRepository = cityRepository;
	}

	/**
	 * GET /api/v1/hotels?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=
	 * All filters optional; unknown cityId → 404 (not an empty page). Validation
	 * of ranges happened in {@link HotelQuery#of} → 400 on violation.
	 */
	public PageResponse<HotelDto> list(HotelQuery query, Pageable pageable) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<HotelDto> page = hotelRepository.findAll(HotelSpecifications.of(query), pageable)
				.map(HotelMapper::toDto);
		return PageResponse.from(page);
	}

	/** GET /api/v1/hotels/{hotelId} — unknown id → 404 via shared handler. */
	public HotelDetailDto get(UUID hotelId) {
		return hotelRepository.findById(hotelId)
				.map(HotelMapper::toDetailDto)
				.orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
	}
}
