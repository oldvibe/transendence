package ma.wcupatlas.modules.matches.controller;

import java.time.Instant;
import java.time.LocalDate;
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

@RestController
@RequestMapping("/api/v1/matches")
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
		// Visitors choose whole days in Morocco, but the database stores exact UTC times.
		Instant from = fromDay == null ? null : CalendarDates.startOfDayInMorocco(fromDay);
		Instant toExclusive = toDay == null ? null : CalendarDates.startOfDayInMorocco(toDay.plusDays(1));
		return matchService.list(cityId, from, toExclusive,
				WebPageables.of(page, size, sort, "kickoffAt", "matchCode"), apiLanguageResolver.resolve(lang));
	}

	@GetMapping("/{matchId}")
	public MatchDetailsDto get(@PathVariable UUID matchId, @RequestParam(required = false) String lang) {
		return matchService.get(matchId, apiLanguageResolver.resolve(lang));
	}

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
		}
		throw new BusinessException(ErrorCode.INVALID_DATE, "Please enter a valid date in YYYY-MM-DD format.");
	}
}
