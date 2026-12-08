package ma.wcupatlas.modules.transport.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.service.TransportOptionService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Transport endpoints — contract: docs/api-conventions.md "Catalog — M3".
 * List-only: GET /api/v1/transport?cityId=&mode= — no detail route. Public GET — SecurityConfig
 * whitelists GET /api/v1/transport.
 */
@RestController
@RequestMapping("/api/v1/transport")
@Tag(name = "Transport", description = "Transport options per city (frozen contract: docs/api-conventions.md, Catalog — M3) — unpaginated list, no detail route")
public class TransportController {

	private static final Map<String, String> SORT_ALIASES = Map.of("name", "name", "price", "price");

	private final TransportOptionService transportOptionService;
	private final ApiLanguageResolver apiLanguageResolver;

	public TransportController(TransportOptionService transportOptionService, ApiLanguageResolver apiLanguageResolver) {
		this.transportOptionService = transportOptionService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

	/**
	 * GET /api/v1/transport?cityId=&mode= → 200 PageResponse&lt;TransportOptionDto&gt;.
	 * Unparseable UUID → 400 via shared handler; unknown mode value → 400
	 * VALIDATION_ERROR.
	 */
	@Operation(summary = "List transport options for a city",
			description = "Paginated catalog list. Unknown cityId → 404; mode must be one of TRAM, BUS, TRAIN, TAXI, WALKING.")
	@GetMapping
	public PageResponse<TransportOptionDto> list(
			@Parameter(description = "Optional — restrict to this city (UUID). Unknown cityId → 404.") @RequestParam(required = false) UUID cityId,
			@Parameter(description = "Optional — one of TRAM, BUS, TRAIN, TAXI, WALKING; anything else → 400") @RequestParam(required = false) String mode,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@Parameter(description = "Optional display language: en, fr, ar; takes precedence over Accept-Language") @RequestParam(required = false) String lang) {
		return transportOptionService.list(new TransportQuery(cityId, TransportQuery.ModeParam.of(mode)),
				WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}
}
