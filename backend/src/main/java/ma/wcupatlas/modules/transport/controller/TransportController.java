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

@RestController
@RequestMapping("/api/v1/transport")
public class TransportController {

	private static final Map<String, String> SORT_ALIASES = Map.of("name", "name", "price", "price");

	private final TransportOptionService transportOptionService;
	private final ApiLanguageResolver apiLanguageResolver;

	public TransportController(TransportOptionService transportOptionService, ApiLanguageResolver apiLanguageResolver) {
		this.transportOptionService = transportOptionService;
		this.apiLanguageResolver = apiLanguageResolver;
	}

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
