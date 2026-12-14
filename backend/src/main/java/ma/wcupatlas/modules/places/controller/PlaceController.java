package ma.wcupatlas.modules.places.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.service.PlaceService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Places endpoints — contract: docs/api-conventions.md "Catalog — M3":
 * GET /api/v1/places?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION and
 * GET /api/v1/places/{placeId}.
 * Public GETs — SecurityConfig whitelists GET /api/v1/places/**.
 */
@RestController
@RequestMapping("/api/v1/places")
@Tag(name = "Places", description = "Points of interest per city — attractions, fan zones, events, stations (frozen contract: docs/api-conventions.md, Catalog — M3)")
public class PlaceController {

	/** Allowed sort keys (lower-cased public key → entity property). */
	private static final Map<String, String> SORT_ALIASES = Map.of("name", "name");

	private final PlaceService placeService;
	private final ApiLanguageResolver apiLanguageResolver;

	public PlaceController(PlaceService placeService, ApiLanguageResolver apiLanguageResolver) {
		this.placeService = placeService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/**
	 * GET /api/v1/places?cityId=&type= → 200 PageResponse&lt;PlaceDto&gt;. Unparseable UUID
	 * → 400 via shared handler; unknown type value → 400 VALIDATION_ERROR.
	 */
	@Operation(summary = "List places for a city",
			description = "Paginated catalog list. Unknown cityId → 404; type must be one of ATTRACTION, FAN_ZONE, EVENT, STATION.")
	@GetMapping
	public PageResponse<PlaceDto> list(
			@Parameter(description = "Optional — restrict to this city (UUID). Unknown cityId → 404.") @RequestParam(required = false) UUID cityId,
			@Parameter(description = "Optional — one of ATTRACTION, FAN_ZONE, EVENT, STATION; anything else → 400") @RequestParam(required = false) String type,
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Allowed fields: name") @RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		return placeService.list(new PlaceQuery(cityId, PlaceQuery.TypeParam.of(type)),
				WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/places/{placeId} → 200 PlaceDetailDto · 404 unknown id */
	@Operation(summary = "Place detail",
			description = "404 NOT_FOUND in the standard error shape when the id is unknown.")
	@GetMapping("/{placeId}")
	public PlaceDetailDto get(@PathVariable UUID placeId, @RequestParam(required = false) String lang) {
		return placeService.get(placeId, apiLanguageResolver.resolve(lang));
	}
}
