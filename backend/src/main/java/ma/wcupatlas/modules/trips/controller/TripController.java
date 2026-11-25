package ma.wcupatlas.modules.trips.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/trips")
public class TripController {

    private final TripService tripService;

    public TripController(TripService tripService) {
        this.tripService = tripService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripDtos.Detail createTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TripRequests.Create request
    ) {
        return tripService.create(principal.userId(), request);
    }

    @GetMapping
    public PageResponse<TripDtos.Summary> listTrips(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) UUID cityId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return tripService.list(
            principal.userId(),
            cityId,
            WebPageables.of(page, size, null)
        );
    }

    @GetMapping("/{tripId}")
    public TripDtos.Detail getTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId
    ) {
        return tripService.get(principal.userId(), tripId);
    }

    @PatchMapping("/{tripId}")
    public TripDtos.Detail updateTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @Valid @RequestBody TripRequests.Update request
    ) {
        return tripService.update(principal.userId(), tripId, request);
    }

    @DeleteMapping("/{tripId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId
    ) {
        tripService.delete(principal.userId(), tripId);
    }

    @PostMapping("/{tripId}/items")
    @ResponseStatus(HttpStatus.CREATED)
    public TripDtos.Item addItem(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @Valid @RequestBody TripRequests.AddItem request
    ) {
        return tripService.addItem(principal.userId(), tripId, request);
    }

    @PatchMapping("/{tripId}/items/{itemId}")
    public TripDtos.Item updateItem(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @PathVariable UUID itemId,
        @Valid @RequestBody TripRequests.UpdateItem request
    ) {
        return tripService.updateItem(
            principal.userId(),
            tripId,
            itemId,
            request
        );
    }

    @DeleteMapping("/{tripId}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @PathVariable UUID itemId
    ) {
        tripService.removeItem(principal.userId(), tripId, itemId);
    }
}
