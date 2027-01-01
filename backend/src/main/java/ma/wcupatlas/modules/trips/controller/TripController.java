package ma.wcupatlas.modules.trips.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trip planner endpoints. Every route
 * requires a session (SecurityConfig: not in the public whitelist) and only
 * ever acts on the signed-in user's own trips. {@code lang} selects the
 * language of catalog names in the response (en, fr, ar).
 */
@RestController
@RequestMapping("/api/v1/trips")
public class TripController {

    private final TripService tripService;
    private final ApiLanguageResolver languageResolver;

    public TripController(TripService tripService, ApiLanguageResolver languageResolver) {
        this.tripService = tripService;
        this.languageResolver = languageResolver;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripDtos.Detail createTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TripRequests.Create request,
        @RequestParam(required = false) String lang
    ) {
        return tripService.create(principal.userId(), request, languageResolver.resolve(lang));
    }

    @GetMapping
    public PageResponse<TripDtos.Summary> listTrips(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam(required = false) UUID cityId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) String lang
    ) {
        return tripService.list(
            principal.userId(),
            cityId,
            WebPageables.of(page, size, null),
            languageResolver.resolve(lang)
        );
    }

    @GetMapping("/{tripId}")
    public TripDtos.Detail getTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @RequestParam(required = false) String lang
    ) {
        return tripService.get(principal.userId(), tripId, languageResolver.resolve(lang));
    }

    @PatchMapping("/{tripId}")
    public TripDtos.Detail updateTrip(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @Valid @RequestBody TripRequests.Update request,
        @RequestParam(required = false) String lang
    ) {
        return tripService.update(principal.userId(), tripId, request, languageResolver.resolve(lang));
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
        @Valid @RequestBody TripRequests.AddItem request,
        @RequestParam(required = false) String lang
    ) {
        return tripService.addItem(principal.userId(), tripId, request, languageResolver.resolve(lang));
    }

    @PatchMapping("/{tripId}/items/{itemId}")
    public TripDtos.Item updateItem(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID tripId,
        @PathVariable UUID itemId,
        @Valid @RequestBody TripRequests.UpdateItem request,
        @RequestParam(required = false) String lang
    ) {
        return tripService.updateItem(
            principal.userId(),
            tripId,
            itemId,
            request,
            languageResolver.resolve(lang)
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
