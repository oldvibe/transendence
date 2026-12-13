package ma.wcupatlas.modules.restaurants.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDetailDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantDto;
import ma.wcupatlas.modules.restaurants.dto.RestaurantQuery;
import ma.wcupatlas.modules.restaurants.service.RestaurantService;
import ma.wcupatlas.shared.dto.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Restaurants endpoints — contract: docs/api-conventions.md "Catalog — M3".
 * Public GETs — SecurityConfig whitelists GET /api/v1/restaurants/**.
 *
 * Sort whitelist uses the public camelCase keys ({@code name}, {@code ratingAvg},
 * {@code distanceToStadiumKm}) translated to entity properties — unknown key →
 * 400 VALIDATION_ERROR.
 */
@RestController
@RequestMapping("/api/v1/restaurants")
@Tag(name = "Restaurants", description = "Restaurant discovery by cuisine, price range and rating (frozen contract: docs/api-conventions.md, Catalog — M3)")
public class RestaurantController {

	/** api-conventions.md sort whitelist → entity properties (T6.1). */
	private static final Map<String, String> SORT_ALIASES = Map.of(
			"name", "name",
			"ratingavg", "ratingAvg",
			"distancetostadiumkm", "distanceKm");

	private final RestaurantService restaurantService;
	private final ApiLanguageResolver apiLanguageResolver;

	public RestaurantController(RestaurantService restaurantService, ApiLanguageResolver apiLanguageResolver) {
		this.restaurantService = restaurantService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/**
	 * GET /api/v1/restaurants?cityId=&cuisine=&priceRange=&minRating=&maxDistanceToStadiumKm=&page=&size=&sort=
	 * → 200 Page&lt;RestaurantDto&gt;. Unparseable numbers/UUID → 400 via shared
	 * handler; unknown priceRange value → 400 VALIDATION_ERROR.
	 */
	@Operation(summary = "Search restaurants",
			description = "Every filter is optional (omitted = no predicate). cuisine and priceRange are stable enum codes; "
					+ "minRating 0–5 inclusive; priceRange must be one of BUDGET, MODERATE, PREMIUM (unknown value "
					+ "→ 400, never silently dropped). Paginated with the frozen PageResponse shape; unknown cityId → 404. "
					+ "distance_km = straight-line km to the city's PRIMARY stadium. "
					+ "Note: no price sort key — restaurants have no numeric price field.")
	@GetMapping
	public PageResponse<RestaurantDto> list(
			@Parameter(description = "Optional — restrict to this city (UUID). Unknown cityId → 404.") @RequestParam(required = false) UUID cityId,
			@Parameter(description = "Optional cuisine code, e.g. MOROCCAN") @RequestParam(required = false) String cuisine,
			@Parameter(description = "Optional — one of BUDGET, MODERATE, PREMIUM; anything else → 400") @RequestParam(required = false) String priceRange,
			@Parameter(description = "Optional 0–5, inclusive") @RequestParam(required = false) BigDecimal minRating,
			@Parameter(description = "Optional straight-line km to the city's primary stadium, inclusive") @RequestParam(required = false) BigDecimal maxDistanceToStadiumKm,
			@Parameter(description = "Optional case-insensitive literal substring of the restaurant name, up to 120 characters; searches original and selected-language names") @RequestParam(required = false) String search,
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Allowed fields: name, ratingAvg, distanceToStadiumKm") @RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		RestaurantQuery query = RestaurantQuery.of(cityId, RestaurantQuery.CuisineParam.of(cuisine),
				RestaurantQuery.PriceRangeParam.of(priceRange), minRating, maxDistanceToStadiumKm, search);
		return restaurantService.list(query, WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/restaurants/{restaurantId} → 200 RestaurantDetailDto · 404 unknown id */
	@Operation(summary = "Restaurant detail",
			description = "404 NOT_FOUND in the standard error shape when the id is unknown.")
	@GetMapping("/{restaurantId}")
	public RestaurantDetailDto get(@PathVariable UUID restaurantId, @RequestParam(required = false) String lang) {
		return restaurantService.get(restaurantId, apiLanguageResolver.resolve(lang));
	}
}
