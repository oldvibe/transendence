package ma.wcupatlas.modules.trips.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.Team;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.Trip;
import ma.wcupatlas.modules.trips.entity.TripItem;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import ma.wcupatlas.modules.trips.repository.TripItemRepository;
import ma.wcupatlas.modules.trips.repository.TripRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.shared.date.CalendarDates;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owner-scoped trip planner (docs/atlasmatch-trips-contract.md).
 *
 * <p>A trip belongs to one user and one city. Its days are derived from the
 * start/end dates; items (match, hotel, restaurant, place or free-text note)
 * sit on one day with a zero-based {@code position} that is kept contiguous
 * per day. Another user's trip, or a trip hidden by moderation, behaves like a
 * missing trip (404). Every write locks the trip row first so concurrent item
 * changes on the same trip cannot hand out the same position twice.
 */
@Service
@Transactional
public class TripService {

    /** The end date can be at most this many days after the start date. */
    private static final long MAX_DAYS_AFTER_START = 7;

    private final CatalogLocalizationService localization;
    private final TripRepository trips;
    private final TripItemRepository items;
    private final UserRepository users;
    private final CityRepository cities;
    private final MatchRepository matches;
    private final HotelRepository hotels;
    private final RestaurantRepository restaurants;
    private final PlaceRepository places;

    public TripService(
        TripRepository trips,
        TripItemRepository items,
        UserRepository users,
        CityRepository cities,
        MatchRepository matches,
        HotelRepository hotels,
        RestaurantRepository restaurants,
        PlaceRepository places,
        CatalogLocalizationService localization
    ) {
        this.localization = localization;
        this.trips = trips;
        this.items = items;
        this.users = users;
        this.cities = cities;
        this.matches = matches;
        this.hotels = hotels;
        this.restaurants = restaurants;
        this.places = places;
    }

    /**
     * Creates an empty trip for the owner in the requested city.
     *
     * @return the new trip with one (empty) day per date in the range
     * @throws ResourceNotFoundException when the owner or city does not exist
     * @throws BusinessException when the trip starts in the past, the dates are reversed
     *     or it ends more than 7 days after its start
     */
    public TripDtos.Detail create(UUID ownerId, TripRequests.Create request, String language) {
        validateDates(request.startDate(), request.endDate());
        validateStartNotPast(request.startDate());
        User owner = users.findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("User", ownerId));
        City city = cities.findById(request.cityId())
            .orElseThrow(() -> new ResourceNotFoundException("City", request.cityId()));
        Trip trip = new Trip();
        trip.setOwner(owner);
        trip.setCity(city);
        trip.setTitle(request.title().trim());
        trip.setStartDate(request.startDate());
        trip.setEndDate(request.endDate());
        return detail(trips.save(trip), language);
    }

    /**
     * Lists the owner's visible trips as summary cards, optionally restricted
     * to one city (used by the "Add to trip" picker). Oldest trips come first,
     * so editing a trip never moves it to another page.
     */
    @Transactional(readOnly = true)
    public PageResponse<TripDtos.Summary> list(UUID ownerId, UUID cityId, Pageable pageable, String language) {
        Pageable stablePage = WebPageables.withStableOrder(pageable);
        Page<Trip> page = cityId == null
            ? trips.findByOwnerIdAndDeletedAtIsNull(ownerId, stablePage)
            : trips.findByOwnerIdAndCityIdAndDeletedAtIsNull(ownerId, cityId, stablePage);
        return PageResponse.from(page.map(trip -> summary(trip, language)));
    }

    /** Returns the full day-by-day view of one of the owner's trips; 404 if it is not theirs. */
    @Transactional(readOnly = true)
    public TripDtos.Detail get(UUID ownerId, UUID tripId, String language) {
        return detail(owned(ownerId, tripId), language);
    }

    /**
     * Partially updates a trip: null fields keep their current value.
     * New dates are rejected when an existing item would fall outside them.
     * Dates that do not change are not checked again, so a trip that has already
     * started, or an old long one, can still be renamed.
     */
    public TripDtos.Detail update(UUID ownerId, UUID tripId, TripRequests.Update request, String language) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        LocalDate start = request.startDate() == null ? trip.getStartDate() : request.startDate();
        LocalDate end = request.endDate() == null ? trip.getEndDate() : request.endDate();
        boolean startChanged = !start.equals(trip.getStartDate());
        if (startChanged || !end.equals(trip.getEndDate())) {
            validateDates(start, end);
        }
        if (startChanged) {
            validateStartNotPast(start);
        }
        boolean everyItemStaysInside = items.findByTripIdOrderByDateAscPositionAsc(tripId).stream()
            .allMatch(item -> isWithin(item.getDate(), start, end));
        if (!everyItemStaysInside) {
            throw new BusinessException(ErrorCode.TRIP_ITEM_OUTSIDE_DATES,
                "The new dates must still include every itinerary item.");
        }
        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new BusinessException(ErrorCode.TRIP_TITLE_REQUIRED, "Trip title is required.");
            }
            trip.setTitle(request.title().trim());
        }
        trip.setStartDate(start);
        trip.setEndDate(end);
        return detail(trip, language);
    }

    /** Permanently deletes one of the owner's trips; its items are removed by the database cascade. */
    public void delete(UUID ownerId, UUID tripId) {
        trips.delete(ownedForUpdate(ownerId, tripId));
    }

    /**
     * Adds an item at the end of its day.
     * Catalog items must exist and belong to the trip's city; notes must not reference anything.
     */
    public TripDtos.Item addItem(UUID ownerId, UUID tripId, TripRequests.AddItem request, String language) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        validateItemRequest(trip, request.type(), request.refId(), request.date());
        TripItem item = new TripItem();
        item.setTrip(trip);
        item.setType(request.type());
        item.setRefId(request.refId());
        item.setDate(request.date());
        item.setTime(request.time());
        item.setNote(blankToNull(request.note()));
        item.setPosition(nextPosition(tripId, request.date()));
        return itemDto(items.save(item), language);
    }

    /**
     * Partially updates an item. A new date moves the item to the end of that
     * day and closes the gap it left behind; {@code time} and {@code note} are
     * only changed when present in the request (an explicit null clears them);
     * {@code position} then reorders the item inside its (possibly new) day.
     */
    public TripDtos.Item updateItem(
        UUID ownerId,
        UUID tripId,
        UUID itemId,
        TripRequests.UpdateItem request,
        String language
    ) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        TripItem item = items.findByIdAndTripId(itemId, tripId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip item", itemId));
        LocalDate newDate = request.date() == null ? item.getDate() : request.date();
        validateItemDate(trip, newDate);
        if (!newDate.equals(item.getDate())) {
            moveToEndOfDay(item, newDate);
        }
        if (request.timePresent()) {
            item.setTime(request.time());
        }
        if (request.notePresent()) {
            item.setNote(blankToNull(request.note()));
        }
        if (request.position() != null) {
            moveWithinDay(item, request.position());
        }
        return itemDto(item, language);
    }

    /** Removes an item and renumbers the remaining items of that day. */
    public void removeItem(UUID ownerId, UUID tripId, UUID itemId) {
        ownedForUpdate(ownerId, tripId);
        TripItem item = items.findByIdAndTripId(itemId, tripId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip item", itemId));
        LocalDate date = item.getDate();
        items.delete(item);
        items.flush();
        renumber(tripId, date);
    }

    /** Loads a visible trip of the owner for reading; 404 otherwise. */
    private Trip owned(UUID ownerId, UUID tripId) {
        return trips.findByIdAndOwnerIdAndDeletedAtIsNull(tripId, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", tripId));
    }

    /** Loads a visible trip of the owner with a row lock, serializing writes on the same trip; 404 otherwise. */
    private Trip ownedForUpdate(UUID ownerId, UUID tripId) {
        return trips.findOwnedForUpdate(tripId, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", tripId));
    }

    /**
     * Rejects years the database cannot store, reversed date ranges and trips
     * that end more than 7 days after their start.
     */
    private void validateDates(LocalDate start, LocalDate end) {
        if (!CalendarDates.hasFourDigitYear(start) || !CalendarDates.hasFourDigitYear(end)) {
            throw new BusinessException(ErrorCode.INVALID_DATE, "Please enter a valid date in YYYY-MM-DD format.");
        }
        if (end.isBefore(start)) {
            throw new BusinessException(ErrorCode.INVALID_TRIP_DATES,
                "The end date must be on or after the start date.");
        }
        if (ChronoUnit.DAYS.between(start, end) > MAX_DAYS_AFTER_START) {
            throw new BusinessException(ErrorCode.TRIP_TOO_LONG, "The end date can be at most 7 days after the start date.");
        }
    }

    /** Rejects a start date before today, in Morocco's time zone. */
    private void validateStartNotPast(LocalDate start) {
        if (start.isBefore(CalendarDates.todayInMorocco())) {
            throw new BusinessException(ErrorCode.TRIP_START_IN_PAST, "The start date must be today or later.");
        }
    }

    /** Rejects an item date outside the trip's inclusive date range. */
    private void validateItemDate(Trip trip, LocalDate date) {
        if (!isWithin(date, trip.getStartDate(), trip.getEndDate())) {
            throw new BusinessException(ErrorCode.TRIP_ITEM_OUTSIDE_DATES, "Choose a date within the trip.");
        }
    }

    /**
     * Validates a new item: date inside the trip, NOTE without a reference,
     * other types with a reference to an existing catalog row of the same city.
     */
    private void validateItemRequest(Trip trip, TripItemType type, UUID refId, LocalDate date) {
        validateItemDate(trip, date);
        if (type == TripItemType.NOTE) {
            if (refId != null) {
                throw new BusinessException(ErrorCode.NOTE_WITH_LINKED_ITEM, "A note doesn't need a linked item.");
            }
            return;
        }
        if (refId == null) {
            throw new BusinessException(ErrorCode.TRIP_ITEM_LINK_REQUIRED, "Choose an item to add to this trip.");
        }
        if (!referencedCityId(type, refId).equals(trip.getCity().getId())) {
            throw new BusinessException(ErrorCode.TRIP_ITEM_FROM_OTHER_CITY,
                "Choose an item from the city for this trip.");
        }
    }

    /**
     * Returns the city of the catalog row an item points to.
     *
     * @throws ResourceNotFoundException when the referenced row does not exist
     */
    private UUID referencedCityId(TripItemType type, UUID refId) {
        return switch (type) {
            case MATCH -> matches.findById(refId)
                .orElseThrow(() -> new ResourceNotFoundException("Match", refId)).getCity().getId();
            case HOTEL -> hotels.findById(refId).filter(Hotel::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", refId)).getCity().getId();
            case RESTAURANT -> restaurants.findById(refId).filter(Restaurant::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", refId)).getCity().getId();
            case PLACE -> places.findById(refId).filter(Place::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Place", refId)).getCity().getId();
            case NOTE -> throw new IllegalArgumentException("A NOTE item has no catalog reference.");
        };
    }

    /**
     * Builds the "My trips" card: the first saved match, the first saved hotel
     * name and the item count. A catalog row deleted since it was saved is skipped.
     */
    private TripDtos.Summary summary(Trip trip, String language) {
        List<TripItem> tripItems = items.findByTripIdOrderByDateAscPositionAsc(trip.getId());
        TripDtos.NextMatch nextMatch = null;
        String hotelName = null;
        for (TripItem item : tripItems) {
            if (item.getType() == TripItemType.MATCH && nextMatch == null) {
                nextMatch = matches.findById(item.getRefId())
                    .map(match -> nextMatch(match, language))
                    .orElse(null);
            }
            if (item.getType() == TripItemType.HOTEL && hotelName == null) {
                hotelName = hotels.findById(item.getRefId())
                    .map(hotel -> translatedName(TranslatableResource.HOTEL, hotel.getId(), hotel.getName(), language))
                    .orElse(null);
            }
        }
        return new TripDtos.Summary(
            trip.getId(),
            trip.getTitle(),
            trip.getCity().getId(),
            cityName(trip.getCity(), language),
            trip.getStartDate(),
            trip.getEndDate(),
            nextMatch,
            hotelName,
            tripItems.size()
        );
    }

    /** Maps a saved match to the compact card shown on a trip summary. */
    private TripDtos.NextMatch nextMatch(Match match, String language) {
        return new TripDtos.NextMatch(
            match.getId(),
            teamName(match.getHomeTeamReference(), match.getHomeTeam(), language),
            teamName(match.getAwayTeamReference(), match.getAwayTeam(), language),
            match.getKickoffAt(),
            stadiumName(match.getCity(), language)
        );
    }

    /** Builds the trip page: one entry per date in the range (empty days included), items in saved order. */
    private TripDtos.Detail detail(Trip trip, String language) {
        Map<LocalDate, List<TripDtos.Item>> itemsByDay = emptyDays(trip.getStartDate(), trip.getEndDate());
        for (TripItem item : items.findByTripIdOrderByDateAscPositionAsc(trip.getId())) {
            itemsByDay.get(item.getDate()).add(itemDto(item, language));
        }
        List<TripDtos.Day> days = itemsByDay.entrySet().stream()
            .map(day -> new TripDtos.Day(day.getKey(), day.getValue()))
            .toList();
        return new TripDtos.Detail(
            trip.getId(),
            trip.getTitle(),
            trip.getCity().getId(),
            cityName(trip.getCity(), language),
            trip.getStartDate(),
            trip.getEndDate(),
            days,
            trip.getUpdatedAt()
        );
    }

    /**
     * Returns an ordered map with an empty list for every date from start to end (inclusive).
     * The loop stops on the end date itself so it never calls {@code plusDays} past it.
     */
    private static Map<LocalDate, List<TripDtos.Item>> emptyDays(LocalDate start, LocalDate end) {
        Map<LocalDate, List<TripDtos.Item>> days = new LinkedHashMap<>();
        LocalDate date = start;
        while (true) {
            days.put(date, new ArrayList<>());
            if (date.equals(end)) {
                return days;
            }
            date = date.plusDays(1);
        }
    }

    /**
     * Maps an item with the display fields of what it points to (localized
     * title, subtitle, image, place type). A NOTE, or an item whose catalog
     * row no longer exists, falls back to the title "Note" with no extras.
     */
    private TripDtos.Item itemDto(TripItem item, String language) {
        String title = "Note";
        String subtitle = null;
        String imageUrl = null;
        String placeType = null;
        switch (item.getType()) {
            case MATCH -> {
                Match match = matches.findById(item.getRefId()).orElse(null);
                if (match != null) {
                    title = teamName(match.getHomeTeamReference(), match.getHomeTeam(), language)
                        + " vs " + teamName(match.getAwayTeamReference(), match.getAwayTeam(), language);
                    subtitle = stadiumName(match.getCity(), language);
                }
            }
            case HOTEL -> {
                Hotel hotel = hotels.findById(item.getRefId()).orElse(null);
                if (hotel != null) {
                    title = translatedName(TranslatableResource.HOTEL, hotel.getId(), hotel.getName(), language);
                    subtitle = hotel.getAddress();
                    imageUrl = hotel.getImageUrl();
                }
            }
            case RESTAURANT -> {
                Restaurant restaurant = restaurants.findById(item.getRefId()).orElse(null);
                if (restaurant != null) {
                    title = translatedName(TranslatableResource.RESTAURANT, restaurant.getId(), restaurant.getName(), language);
                    subtitle = restaurant.getAddress();
                    imageUrl = restaurant.getImageUrl();
                }
            }
            case PLACE -> {
                Place place = places.findById(item.getRefId()).orElse(null);
                if (place != null) {
                    title = translatedName(TranslatableResource.PLACE, place.getId(), place.getName(), language);
                    subtitle = place.getAddress();
                    imageUrl = place.getImageUrl();
                    placeType = place.getType().name();
                }
            }
            case NOTE -> {
                // A note only carries the user's own text, returned in the note field.
            }
        }
        return new TripDtos.Item(
            item.getId(),
            item.getType(),
            item.getRefId(),
            title,
            subtitle,
            imageUrl,
            placeType,
            item.getDate(),
            item.getTime(),
            item.getPosition(),
            item.getNote()
        );
    }

    /** Returns the catalog row's name in the requested language, or the English fallback. */
    private String translatedName(TranslatableResource type, UUID id, String fallback, String language) {
        CatalogTranslation translation = localization.forResources(type, List.of(id), language).get(id);
        return CatalogTranslation.nameOr(translation, fallback);
    }

    /** Returns the city's name in the requested language, or its English name. */
    private String cityName(City city, String language) {
        return translatedName(TranslatableResource.CITY, city.getId(), city.getName(), language);
    }

    /** Returns the city's stadium name in the requested language, or its English name. */
    private String stadiumName(City city, String language) {
        CatalogTranslation translation = localization
            .forResources(TranslatableResource.CITY, List.of(city.getId()), language).get(city.getId());
        return CatalogTranslation.stadiumNameOr(translation, city.getStadiumName());
    }

    /**
     * Returns a team's localized name. Older matches may only have the legacy
     * free-text team name ({@code fallback}) and no team reference.
     */
    private String teamName(Team team, String fallback, String language) {
        return team == null ? fallback : translatedName(TranslatableResource.TEAM, team.getId(), team.getName(), language);
    }

    /** Position for an item appended at the end of a day (= number of items already on it). */
    private int nextPosition(UUID tripId, LocalDate date) {
        return items.findByTripIdAndDateOrderByPositionAsc(tripId, date).size();
    }

    /**
     * Moves an item to the end of another day, then renumbers the day it left.
     * The target position is computed before the date changes: otherwise the
     * query auto-flush would already count the moved item on the new day and
     * leave a gap in the positions.
     */
    private void moveToEndOfDay(TripItem item, LocalDate newDate) {
        UUID tripId = item.getTrip().getId();
        LocalDate previousDate = item.getDate();
        int position = nextPosition(tripId, newDate);
        item.setDate(newDate);
        item.setPosition(position);
        renumber(tripId, previousDate);
    }

    /**
     * Moves an item to {@code requested} inside its day and renumbers the day.
     * A position past the end places the item last.
     */
    private void moveWithinDay(TripItem item, int requested) {
        if (requested < 0) {
            throw new BusinessException(ErrorCode.INVALID_SORT, "Choose a position of zero or higher.");
        }
        List<TripItem> day = new ArrayList<>(
            items.findByTripIdAndDateOrderByPositionAsc(item.getTrip().getId(), item.getDate()));
        day.removeIf(other -> other.getId().equals(item.getId()));
        day.add(Math.min(requested, day.size()), item);
        assignPositions(day);
    }

    /** Rewrites the positions of one day as 0, 1, 2, … in their current order. */
    private void renumber(UUID tripId, LocalDate date) {
        assignPositions(items.findByTripIdAndDateOrderByPositionAsc(tripId, date));
    }

    /** Sets each item's position to its index in the list. */
    private static void assignPositions(List<TripItem> orderedItems) {
        for (int index = 0; index < orderedItems.size(); index++) {
            orderedItems.get(index).setPosition(index);
        }
    }

    /** True when {@code date} lies in the inclusive range [start, end]. */
    private static boolean isWithin(LocalDate date, LocalDate start, LocalDate end) {
        return !date.isBefore(start) && !date.isAfter(end);
    }

    /** Trims user text and stores blank text as null. */
    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }
}
