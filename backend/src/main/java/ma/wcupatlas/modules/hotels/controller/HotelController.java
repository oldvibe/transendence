package ma.wcupatlas.modules.hotels.controller;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.hotels.dto.HotelDetailDto;
import ma.wcupatlas.modules.hotels.dto.HotelDto;
import ma.wcupatlas.modules.hotels.dto.HotelQuery;
import ma.wcupatlas.modules.hotels.service.HotelService;
import ma.wcupatlas.modules.pagination.WebPageables;
import ma.wcupatlas.shared.dto.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Hotels endpoints — contract: docs/api-conventions.md "Catalog — M3".
 * Public GETs once M1's SecurityConfig whitelist lands.
 *
 * Sort whitelist uses the frozen contract keys ({@code price},
 * {@code rating_avg}, {@code distance_km}) translated to entity properties —
 * unknown key → 400 VALIDATION_ERROR.
 */
@RestController
@RequestMapping("/api/v1/hotels")
public class HotelController {

	/** api-conventions.md sort whitelist → entity properties (T5.3). */
	private static final Map<String, String> SORT_ALIASES = Map.of(
			"rating_avg", "ratingAvg",
			"price", "pricePerNight",
			"distance_km", "distanceKm");

	private final HotelService hotelService;

	public HotelController(HotelService hotelService) {
		this.hotelService = hotelService;
	}

	/**
	 * GET /api/v1/hotels?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=
	 * → 200 Page&lt;HotelDto&gt;. Unparseable numbers/UUID → 400 via shared handler.
	 */
	@GetMapping
	public PageResponse<HotelDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) BigDecimal minPrice,
			@RequestParam(required = false) BigDecimal maxPrice,
			@RequestParam(required = false) Integer minStars,
			@RequestParam(required = false) BigDecimal minRating,
			@RequestParam(required = false) BigDecimal maxDistanceKm,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		HotelQuery query = HotelQuery.of(cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm);
		return hotelService.list(query, WebPageables.ofAliased(page, size, sort, SORT_ALIASES));
	}

	/** GET /api/v1/hotels/{hotelId} → 200 HotelDetailDto · 404 unknown id */
	@GetMapping("/{hotelId}")
	public HotelDetailDto get(@PathVariable UUID hotelId) {
		return hotelService.get(hotelId);
	}
}
