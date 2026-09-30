package ma.wcupatlas.modules.cities.controller;

import java.util.UUID;
import ma.wcupatlas.modules.cities.dto.CityDetailDto;
import ma.wcupatlas.modules.cities.dto.CityDto;
import ma.wcupatlas.modules.cities.service.CityService;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.pagination.WebPageables;
import ma.wcupatlas.shared.dto.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cities endpoints — contract: docs/api-conventions.md "Cities & matches — M3".
 * GETs are public (no token) once M1 lands the SecurityConfig whitelist.
 */
@RestController
@RequestMapping("/api/v1/cities")
public class CityController {

	private final CityService cityService;
	private final ma.wcupatlas.modules.matches.service.MatchService matchService;

	public CityController(CityService cityService, ma.wcupatlas.modules.matches.service.MatchService matchService) {
		this.cityService = cityService;
		this.matchService = matchService;
	}

	/** GET /api/v1/cities?page=&size=&sort= → 200 Page&lt;CityDto&gt; */
	@GetMapping
	public PageResponse<CityDto> list(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		return cityService.list(WebPageables.of(page, size, sort, "name", "slug", "stadiumName"));
	}

	/** GET /api/v1/cities/{cityId} → 200 CityDetailDto · 404 unknown id */
	@GetMapping("/{cityId}")
	public CityDetailDto get(@PathVariable UUID cityId) {
		return cityService.get(cityId);
	}

	/** GET /api/v1/cities/{cityId}/matches?page=&size= → 200 Page&lt;MatchDto&gt; */
	@GetMapping("/{cityId}/matches")
	public PageResponse<MatchDto> listMatches(
			@PathVariable UUID cityId,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return matchService.listByCity(cityId, WebPageables.of(page, size, null, "kickoffAt"));
	}
}
