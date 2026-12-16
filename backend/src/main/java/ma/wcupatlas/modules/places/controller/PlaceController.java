package ma.wcupatlas.modules.places.controller;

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
 * Place endpoints (docs/api-conventions.md). They are public: {@code SecurityConfig}
 * allows GET on this path without signing in.
 */
@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

	/**
	 * Sort keys a client may use (in lower case) → entity property. Any other key
	 * answers 400, so nobody can sort by a field that we did not choose to expose.
	 */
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
	@GetMapping
	public PageResponse<PlaceDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String type,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		return placeService.list(new PlaceQuery(cityId, PlaceQuery.TypeParam.of(type)),
				WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/places/{placeId} → 200 PlaceDetailDto · 404 unknown id */
	@GetMapping("/{placeId}")
	public PlaceDetailDto get(@PathVariable UUID placeId, @RequestParam(required = false) String lang) {
		return placeService.get(placeId, apiLanguageResolver.resolve(lang));
	}
}
