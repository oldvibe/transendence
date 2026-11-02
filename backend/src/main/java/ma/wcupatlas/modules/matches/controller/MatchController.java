package ma.wcupatlas.modules.matches.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.matches.dto.MatchDetailDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.service.MatchService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Matches endpoints — contract: docs/api-conventions.md "Cities & matches — M3".
 * GETs are public (no token) — SecurityConfig whitelists GET /api/v1/matches/**.
 */
@RestController
@RequestMapping("/api/v1/matches")
@Tag(name = "Matches", description = "World Cup fixtures across all host cities (frozen contract: docs/api-conventions.md, Cities & matches — M3)")
public class MatchController {

	private final MatchService matchService;
	private final ApiLanguageResolver apiLanguageResolver;

	public MatchController(MatchService matchService, ApiLanguageResolver apiLanguageResolver) {
		this.matchService = matchService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/**
	 * GET /api/v1/matches?cityId=&dateFrom=&dateTo=&page=&size= → 200 Page&lt;MatchDto&gt;
	 * Unparseable dates → 400 via the shared handler, never empty results (contract).
	 */
	@Operation(summary = "List matches",
			description = "All fixtures, optionally filtered, paginated with the frozen PageResponse shape. "
					+ "Sort whitelist: kickoffAt, matchCode — unknown key → 400 VALIDATION_ERROR. "
					+ "dateFrom/dateTo bounds are inclusive.")
	@GetMapping
	public PageResponse<MatchDto> list(
			@Parameter(description = "Optional — restrict to this city (UUID). Unknown cityId → 404, never an empty page.") @RequestParam(required = false) UUID cityId,
			@Parameter(description = "Optional ISO-8601 instant filter, inclusive — e.g. 2026-06-14T18:00:00Z. Unparseable → 400.") @RequestParam(required = false) String dateFrom,
			@Parameter(description = "Optional ISO-8601 instant filter, inclusive — e.g. 2026-07-19T20:00:00Z. Unparseable → 400.") @RequestParam(required = false) String dateTo,
			@Parameter(description = "Zero-based page index", example = "0") @RequestParam(defaultValue = "0") int page,
			@Parameter(description = "Page size, max 100 (silently clamped)", example = "20") @RequestParam(defaultValue = "20") int size,
			@Parameter(description = "Whitelisted: kickoffAt, matchCode") @RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		Instant from = parseDate(dateFrom, "dateFrom");
		Instant to = parseDate(dateTo, "dateTo");
		return matchService.list(cityId, from, to,
				WebPageables.of(page, size, sort, "kickoffAt", "matchCode"), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/matches/{matchId} → 200 MatchDetailDto · 404 unknown id */
	@Operation(summary = "Match detail",
			description = "404 NOT_FOUND in the standard error shape when the id is unknown.")
	@GetMapping("/{matchId}")
	public MatchDetailDto get(@PathVariable UUID matchId, @RequestParam(required = false) String lang) {
		return matchService.get(matchId, apiLanguageResolver.resolve(lang));
	}

	private static Instant parseDate(String value, String field) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return Instant.parse(value);
		} catch (DateTimeParseException e) {
			// Shared handler maps BusinessException to 400 — standard error shape only.
			throw new BusinessException(field + ": invalid ISO-8601 instant (expected e.g. 2026-06-14T18:00:00Z)");
		}
	}
}
