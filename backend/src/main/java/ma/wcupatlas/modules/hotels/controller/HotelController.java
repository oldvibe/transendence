package ma.wcupatlas.modules.hotels.controller;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.service.HotelService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/hotels")
public class HotelController {

	private static final Map<String, String> SORT_ALIASES = Map.of(
			"pricepernight", "pricePerNight",
			"ratingavg", "ratingAvg",
			"stars", "stars",
			"distancetostadiumkm", "distanceKm",
			"name", "name");

	private final HotelService hotelService;
	private final ApiLanguageResolver apiLanguageResolver;

	public HotelController(HotelService hotelService, ApiLanguageResolver apiLanguageResolver) {
		this.hotelService = hotelService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	@GetMapping
	public PageResponse<HotelDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(required = false) Integer minStars,
			@RequestParam(required = false) BigDecimal minRating,
			@RequestParam(required = false) BigDecimal maxDistanceToStadiumKm,
			@RequestParam(required = false) BigDecimal maxDistanceToTransportKm,
			@RequestParam(required = false) String type,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		HotelQuery query = HotelQuery.of(cityId, minPrice, maxPrice, minStars, minRating,
				maxDistanceToStadiumKm, maxDistanceToTransportKm, HotelQuery.HotelTypeParam.of(type));
		return hotelService.list(query, WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	@GetMapping("/{hotelId}")
	public HotelDetailDto get(@PathVariable UUID hotelId, @RequestParam(required = false) String lang) {
		return hotelService.get(hotelId, apiLanguageResolver.resolve(lang));
	}
}
