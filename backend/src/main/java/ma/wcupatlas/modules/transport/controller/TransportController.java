package ma.wcupatlas.modules.transport.controller;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.transport.dto.TransportOptionDto;
import ma.wcupatlas.modules.transport.dto.TransportQuery;
import ma.wcupatlas.modules.transport.service.TransportOptionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Transport endpoints — contract: docs/api-conventions.md "Catalog — M3".
 * List-only: GET /api/v1/transport?cityId=&mode= — no detail route, no
 * paging/sort params in the frozen contract. Public GET once M1's
 * SecurityConfig whitelist lands.
 */
@RestController
@RequestMapping("/api/v1/transport")
public class TransportController {

	private final TransportOptionService transportOptionService;

	public TransportController(TransportOptionService transportOptionService) {
		this.transportOptionService = transportOptionService;
	}

	/**
	 * GET /api/v1/transport?cityId=&mode= → 200 List&lt;TransportOptionDto&gt;.
	 * Unparseable UUID → 400 via shared handler; unknown mode value → 400
	 * VALIDATION_ERROR.
	 */
	@GetMapping
	public List<TransportOptionDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String mode) {
		return transportOptionService.list(new TransportQuery(cityId, TransportQuery.ModeParam.of(mode)));
	}
}
