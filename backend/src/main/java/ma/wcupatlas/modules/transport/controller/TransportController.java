package ma.wcupatlas.modules.transport.controller;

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
 * Transport endpoints (docs/api-conventions.md). They are public: {@code SecurityConfig}
 * allows GET on this path without signing in.
 */
@RestController
@RequestMapping("/api/v1/transport")
public class TransportController {

	/**
	 * Sort keys a client may use (in lower case) → entity property. Any other key
	 * answers 400, so nobody can sort by a field that we did not choose to expose.
	 */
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
	@GetMapping
	public PageResponse<TransportOptionDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String mode,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size,
			@RequestParam(required = false) String sort,
			@RequestParam(required = false) String lang) {
		return transportOptionService.list(new TransportQuery(cityId, TransportQuery.ModeParam.of(mode)),
				WebPageables.ofAliased(page, size, sort, SORT_ALIASES), apiLanguageResolver.resolve(lang));
	}
}
