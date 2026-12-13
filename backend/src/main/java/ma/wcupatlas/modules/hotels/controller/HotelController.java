package ma.wcupatlas.modules.hotels.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/**
 * Hotels endpoints — contract: docs/api-conventions.md "Catalog — M3".
 * GETs are public (no session required) — SecurityConfig whitelists GET /api/v1/hotels/**.
 *
	 * Sort whitelist uses public contract keys translated to entity properties —
 * unknown key → 400 VALIDATION_ERROR.
 */
@RestController
@RequestMapping("/api/v1/hotels")
@Tag(name = "Hotels", description = "Hotel/riad/apartment/hostel search with the full filter set (frozen contract: docs/api-conventions.md, Catalog — M3)")
public class HotelController {

	/** api-conventions.md sort whitelist → entity properties (T5.3). */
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

	/**
	 * GET /api/v1/hotels?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceToStadiumKm=&maxDistanceToTransportKm=&type=&page=&size=&sort=
	 * → 200 Page&lt;HotelDto&gt;. Unparseable numbers/UUID → 400 via shared handler.
	 */
	@Operation(summary = "Search hotels",
			description = "Every filter is optional (omitted = no predicate) and inclusive. Paginated with the frozen "
					+ "PageResponse shape; defaults page=0, size=20, max size=100 (silently clamped). "
					+ "Range violations (maxPrice < minPrice, minStars outside 1–5, minRating outside 0–5, negatives) → 400; "
					+ "unknown cityId → 404, never an empty page. distance_km = straight-line km to the city's PRIMARY stadium.")
	@GetMapping
	public PageResponse<HotelDto> list(
			@Parameter(description = "Optional — restrict to this city (UUID). Unknown cityId → 404.") @RequestParam(required = false) UUID cityId,
			@Parameter(description = "Optional min price per night, MAD, inclusive") @RequestParam(required = false) BigDecimal minPrice,
			@Parameter(description = "Optional max price per night, MAD, inclusive; must be >= minPrice") @RequestParam(required = false) BigDecimal maxPrice,
			@Parameter(description = "Optional 1–5, inclusive; hotels without stars are excluded when set") @RequestParam(required = false) Integer minStars,
			@Parameter(description = "Optional 0–5, inclusive") @RequestParam(required = false) BigDecimal minRating,
			@Parameter(description = "Optional straight-line km to the city's primary stadium, inclusive") @RequestParam(required = false) BigDecimal maxDistanceToStadiumKm,
			@Parameter(description = "Optional straight-line km to a transport option, inclusive") @RequestParam(required = false) BigDecimal maxDistanceToTransportKm,
			@Parameter(description = "Optional hotel type: HOTEL, RIAD, APARTMENT, HOSTEL") @RequestParam(required = false) String type,
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Allowed fields: pricePerNight, ratingAvg, stars, distanceToStadiumKm, name") @RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		HotelQuery query = HotelQuery.of(cityId, minPrice, maxPrice, minStars, minRating,
				maxDistanceToStadiumKm, maxDistanceToTransportKm, HotelQuery.HotelTypeParam.of(type));
		return hotelService.list(query, WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/hotels/{hotelId} → 200 HotelDetailDto · 404 unknown id */
	@Operation(summary = "Hotel detail",
			description = "404 NOT_FOUND in the standard error shape when the id is unknown.")
	@GetMapping("/{hotelId}")
	public HotelDetailDto get(@PathVariable UUID hotelId, @RequestParam(required = false) String lang) {
		return hotelService.get(hotelId, apiLanguageResolver.resolve(lang));
	}
}
