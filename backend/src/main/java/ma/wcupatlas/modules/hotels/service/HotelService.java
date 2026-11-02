package ma.wcupatlas.modules.hotels.service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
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
	private final CatalogLocalizationService catalogLocalizationService;

	public HotelService(HotelRepository hotelRepository, CityRepository cityRepository,
			CatalogLocalizationService catalogLocalizationService) {
		this.hotelRepository = hotelRepository;
		this.cityRepository = cityRepository;
		this.catalogLocalizationService = catalogLocalizationService;
	}

	/**
	 * GET /api/v1/hotels?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=
	 * All filters optional; unknown cityId → 404 (not an empty page). Validation
	 * of ranges happened in {@link HotelQuery#of} → 400 on violation.
	 */
	public PageResponse<HotelDto> list(HotelQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<ma.wcupatlas.modules.hotels.entity.Hotel> hotels = hotelRepository.findAll(HotelSpecifications.of(query), pageable);
		Map<UUID, CatalogTranslation> hotelTranslations = catalogLocalizationService.forResources(
				TranslatableResource.HOTEL, hotels.getContent().stream().map(ma.wcupatlas.modules.hotels.entity.Hotel::getId).toList(), language);
		Map<UUID, CatalogTranslation> cityTranslations = catalogLocalizationService.forResources(
				TranslatableResource.CITY, hotels.getContent().stream().map(hotel -> hotel.getCity().getId()).toList(), language);
		Page<HotelDto> page = hotels.map(hotel -> HotelMapper.toDto(hotel,
				hotelTranslations.get(hotel.getId()), cityTranslations.get(hotel.getCity().getId())));
		return PageResponse.from(page);
	}

	/** GET /api/v1/hotels/{hotelId} — unknown id → 404 via shared handler. */
	public HotelDetailDto get(UUID hotelId, String language) {
		return hotelRepository.findById(hotelId)
				.map(hotel -> HotelMapper.toDetailDto(hotel,
						catalogLocalizationService.forResources(TranslatableResource.HOTEL, Collections.singletonList(hotel.getId()), language).get(hotel.getId()),
						catalogLocalizationService.forResources(TranslatableResource.CITY, Collections.singletonList(hotel.getCity().getId()), language).get(hotel.getCity().getId())))
				.orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
	}
}
