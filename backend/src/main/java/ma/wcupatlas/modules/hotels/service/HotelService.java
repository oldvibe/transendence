package ma.wcupatlas.modules.hotels.service;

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
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.mapper.HotelMapper;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.pagination.WebPageables;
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

	public PageResponse<HotelDto> list(HotelQuery query, Pageable pageable, String language) {
		if (query.cityId() != null && !cityRepository.existsById(query.cityId())) {
			throw new ResourceNotFoundException("City", query.cityId());
		}
		Page<Hotel> hotels = hotelRepository.findAll(HotelSpecifications.of(query),
				WebPageables.withStableOrder(pageable));
		List<UUID> hotelIds = hotels.getContent().stream().map(Hotel::getId).toList();
		Map<UUID, CatalogTranslation> hotelTranslations = catalogLocalizationService.forResources(
				TranslatableResource.HOTEL, hotelIds, language);
		Page<HotelDto> page = hotels.map(hotel -> HotelMapper.toDto(hotel,
				hotelTranslations.get(hotel.getId())));
		return PageResponse.from(page);
	}

	public HotelDetailDto get(UUID hotelId, String language) {
		Hotel hotel = hotelRepository.findById(hotelId)
				.orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
		CatalogTranslation translation = catalogLocalizationService.forResource(
				TranslatableResource.HOTEL, hotelId, language);
		return HotelMapper.toDetailDto(hotel, translation);
	}
}
