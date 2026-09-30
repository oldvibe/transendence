package ma.wcupatlas.modules.transport.service;

import java.util.List;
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

	public TransportOptionService(TransportOptionRepository transportOptionRepository,
			CityRepository cityRepository) {
		this.transportOptionRepository = transportOptionRepository;
		this.cityRepository = cityRepository;
	}

	/**
	 * GET /api/v1/transport?cityId=&mode= → 200 List&lt;TransportOptionDto&gt;.
	 * Both filters optional; unknown cityId → 404 (not an empty list); unknown
	 * mode → 400 via {@link TransportQuery.ModeParam#toEnum}.
	 */
	public List<TransportOptionDto> list(TransportQuery query) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		// Sort by city NAME (not the city_id FK) so cross-city order is stable.
		return transportOptionRepository
				.findAll(TransportSpecifications.of(query), Sort.by(Sort.Direction.ASC, "city.name", "name"))
				.stream()
				.map(TransportOptionMapper::toDto)
				.toList();
	}
}
