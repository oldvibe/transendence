package ma.wcupatlas.modules.places.controller;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.places.dto.PlaceDetailDto;
import ma.wcupatlas.modules.places.dto.PlaceDto;
import ma.wcupatlas.modules.places.dto.PlaceQuery;
import ma.wcupatlas.modules.places.service.PlaceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Places endpoints — contract: docs/api-conventions.md "Catalog — M3":
 * GET /api/v1/places?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION and
 * GET /api/v1/places/{placeId}. No paging/sort params in the frozen contract.
 * Public GETs once M1's SecurityConfig whitelist lands.
 */
@RestController
@RequestMapping("/api/v1/places")
public class PlaceController {

	private final PlaceService placeService;

	public PlaceController(PlaceService placeService) {
		this.placeService = placeService;
	}

	/**
	 * GET /api/v1/places?cityId=&type= → 200 List&lt;PlaceDto&gt;. Unparseable UUID
	 * → 400 via shared handler; unknown type value → 400 VALIDATION_ERROR.
	 */
	@GetMapping
	public List<PlaceDto> list(
			@RequestParam(required = false) UUID cityId,
			@RequestParam(required = false) String type) {
		return placeService.list(new PlaceQuery(cityId, PlaceQuery.TypeParam.of(type)));
	}

	/** GET /api/v1/places/{placeId} → 200 PlaceDetailDto · 404 unknown id */
	@GetMapping("/{placeId}")
	public PlaceDetailDto get(@PathVariable UUID placeId) {
		return placeService.get(placeId);
	}
}
