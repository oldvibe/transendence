package ma.wcupatlas.modules.matches.controller;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.matches.dto.MatchDetailsDto;
import ma.wcupatlas.modules.matches.dto.MatchDto;
import ma.wcupatlas.modules.matches.service.MatchService;
import ma.wcupatlas.shared.date.CalendarDates;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Matches endpoints — contract: docs/api-conventions.md "Cities & matches — M3".
 * GETs are public (no session required) — SecurityConfig whitelists GET /api/v1/matches/**.
 */
@RestController
@RequestMapping("/api/v1/matches")
public class MatchController {

	private static final ZoneId MOROCCO_TIME = ZoneId.of("Africa/Casablanca");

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
	@GetMapping
	public PageResponse<MatchDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String dateFrom,
			@RequestParam(required = false) String dateTo,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		LocalDate fromDay = parseDate(dateFrom);
		LocalDate toDay = parseDate(dateTo);
		Instant from = fromDay == null ? null : startOfMoroccoDay(fromDay);
		Instant toExclusive = toDay == null ? null : startOfMoroccoDay(toDay.plusDays(1));
		return matchService.list(cityId, from, toExclusive,
				WebPageables.of(page, size, sort, "kickoffAt", "matchCode"), apiLanguageResolver.resolve(lang));
	}

	/** GET /api/v1/matches/{matchId} → 200 MatchDetailsDto · 404 unknown id */
	@GetMapping("/{matchId}")
	public MatchDetailsDto get(@PathVariable UUID matchId, @RequestParam(required = false) String lang) {
		return matchService.get(matchId, apiLanguageResolver.resolve(lang));
	}

	/**
	 * Parses an optional ISO date ({@code YYYY-MM-DD}).
	 *
	 * @return null for a missing or blank value
	 * @throws BusinessException 400 INVALID_DATE when the value is not a valid date
	 */
	private static LocalDate parseDate(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			LocalDate date = LocalDate.parse(value);
			if (CalendarDates.hasFourDigitYear(date)) {
				return date;
			}
		} catch (DateTimeParseException e) {
			// Not an ISO date: rejected below with the same message as an unsupported year.
		}
		throw new BusinessException(ErrorCode.INVALID_DATE, "Please enter a valid date in YYYY-MM-DD format.");
	}

	/** Midnight of {@code day} in Morocco time, so date filters follow the local match calendar. */
	private static Instant startOfMoroccoDay(LocalDate day) {
		return day.atStartOfDay(MOROCCO_TIME).toInstant();
	}
}
