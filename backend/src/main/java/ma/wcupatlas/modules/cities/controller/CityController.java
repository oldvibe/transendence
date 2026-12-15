package ma.wcupatlas.modules.cities.controller;

import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.service.CityService;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.service.MatchService;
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
public class CityController {

	private final CityService cityService;
	private final MatchService matchService;
	private final ApiLanguageResolver apiLanguageResolver;

	public CityController(CityService cityService, MatchService matchService,
			ApiLanguageResolver apiLanguageResolver) {
		this.cityService = cityService;
		this.matchService = matchService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/** GET /api/v1/cities?page=&size=&sort= → 200 Page&lt;CityDto&gt; */
	@GetMapping
	public PageResponse<CityDto> list(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		return cityService.list(WebPageables.of(page, size, sort, "name", "slug", "stadiumName"), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/cities/{cityId} → 200 CityDetailDto · 404 unknown id */
	@GetMapping("/{cityId}")
	public CityDetailDto get(@PathVariable UUID cityId, @RequestParam(required = false) String lang) {
		return cityService.get(cityId, apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/cities/{cityId}/matches?page=&size= → 200 Page&lt;MatchDto&gt; */
	@GetMapping("/{cityId}/matches")
	public PageResponse<MatchDto> listMatches(
			@PathVariable UUID cityId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String lang) {
		return matchService.listByCity(cityId, WebPageables.of(page, size, null, "kickoffAt"), apiLanguageResolver.resolve(lang));
	}
}
