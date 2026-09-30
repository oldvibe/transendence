package ma.wcupatlas.modules.matches.controller;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import ma.wcupatlas.modules.matches.dto.MatchDetailDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.service.MatchService;
import ma.wcupatlas.modules.pagination.WebPageables;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Matches endpoints — contract: docs/api-conventions.md "Cities & matches — M3".
 * GETs are public once M1's SecurityConfig whitelist lands.
 */
@RestController
@RequestMapping("/api/v1/matches")
public class MatchController {

	private final MatchService matchService;

	public MatchController(MatchService matchService) {
		this.matchService = matchService;
	}

	/**
	 * GET /api/v1/matches?cityId=&dateFrom=&dateTo=&page=&size= → 200 Page&lt;MatchDto&gt;
	 * Unparseable dates → 400 via the shared handler, never empty results (contract).
	 */
	@GetMapping
	public PageResponse<MatchDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String dateFrom,
			@RequestParam(required = false) String dateTo,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort) {
		Instant from = parseDate(dateFrom, "dateFrom");
		Instant to = parseDate(dateTo, "dateTo");
		return matchService.list(cityId, from, to,
				WebPageables.of(page, size, sort, "kickoffAt", "matchCode"));
	}

	/** GET /api/v1/matches/{matchId} → 200 MatchDetailDto · 404 unknown id */
	@GetMapping("/{matchId}")
	public MatchDetailDto get(@PathVariable UUID matchId) {
		return matchService.get(matchId);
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
