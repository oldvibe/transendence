package ma.wcupatlas.modules.restaurants.controller;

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
	@GetMapping
	public PageResponse<RestaurantDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String cuisine,
			@RequestParam(required = false) String priceRange,
			@RequestParam(required = false) BigDecimal minRating,
			@RequestParam(required = false) BigDecimal maxDistanceToStadiumKm,
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		RestaurantQuery query = RestaurantQuery.of(cityId, RestaurantQuery.CuisineParam.of(cuisine),
				RestaurantQuery.PriceRangeParam.of(priceRange), minRating, maxDistanceToStadiumKm, search);
		return restaurantService.list(query, WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/restaurants/{restaurantId} → 200 RestaurantDetailDto · 404 unknown id */
	@GetMapping("/{restaurantId}")
	public RestaurantDetailDto get(@PathVariable UUID restaurantId, @RequestParam(required = false) String lang) {
		return restaurantService.get(restaurantId, apiLanguageResolver.resolve(lang));
	}
}
