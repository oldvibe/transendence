package ma.wcupatlas.modules.cities.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.service.CityService;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cities endpoints — contract: docs/api-conventions.md "Cities & matches — M3".
 * GETs are public (no session required) — SecurityConfig whitelists GET /api/v1/cities/**.
 */
@RestController
@RequestMapping("/api/v1/cities")
@Tag(name = "Cities", description = "Host cities and their matches — the browse entry point (frozen contract: docs/api-conventions.md, Cities & matches — M3)")
public class CityController {

	private final CityService cityService;
	private final ma.wcupatlas.modules.matches.service.MatchService matchService;
	private final ApiLanguageResolver apiLanguageResolver;

	public CityController(CityService cityService, ma.wcupatlas.modules.matches.service.MatchService matchService,
			ApiLanguageResolver apiLanguageResolver) {
		this.cityService = cityService;
		this.matchService = matchService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/** GET /api/v1/cities?page=&size=&sort= → 200 Page&lt;CityDto&gt; */
	@Operation(summary = "List host cities",
			description = "Paginated with the frozen PageResponse shape {content, page, size, totalElements, totalPages}. "
					+ "Defaults: page=0, size=20, max size=100 (silently clamped). "
					+ "Sort whitelist: name, slug, stadiumName (append ,asc|,desc) — unknown key → 400 VALIDATION_ERROR.")
	@GetMapping
	public PageResponse<CityDto> list(
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Whitelisted: name, slug, stadiumName — e.g. sort=name,desc") @RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		return cityService.list(WebPageables.of(page, size, sort, "name", "slug", "stadiumName"), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/cities/{cityId} → 200 CityDetailDto · 404 unknown id */
	@Operation(summary = "City detail",
			description = "404 NOT_FOUND in the standard error shape when the id is unknown.")
	@GetMapping("/{cityId}")
	public CityDetailDto get(@PathVariable UUID cityId, @RequestParam(required = false) String lang) {
		return cityService.get(cityId, apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/cities/{cityId}/matches?page=&size= → 200 Page&lt;MatchDto&gt; */
	@Operation(summary = "Matches for a city",
			description = "The city's fixtures, paginated (sorted by kickoffAt) in the frozen PageResponse shape. "
					+ "404 when the city id is unknown — never an empty page.")
	@GetMapping("/{cityId}/matches")
	public PageResponse<MatchDto> listMatches(
			@Parameter(description = "City UUID") @PathVariable UUID cityId,
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Optional display language: en, fr, ar") @RequestParam(required = false) String lang) {
		return matchService.listByCity(cityId, WebPageables.of(page, size, null, "kickoffAt"), apiLanguageResolver.resolve(lang));
	}
}
