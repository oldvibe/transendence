package ma.wcupatlas.modules.trips.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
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
import ma.wcupatlas.modules.trips.mapper.TripMapper;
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
 * Business rules of the trip planner (docs/atlasmatch-trips-contract.md).
 *
 * <p>A trip belongs to one user and one city, and lasts from its start date to
 * its end date. Each item (match, hotel, restaurant, place or note) is on one
 * day of the trip, at a {@code position} that starts at 0 and has no gaps.
 *
 * <p>Three rules apply everywhere:
 * <ul>
 *   <li><b>Ownership:</b> every trip is loaded by its id <i>and</i> its owner's id.
 *       Someone else's trip answers 404 and not 403, so nobody can find out
 *       which trips exist. A trip hidden by an admin also answers 404.</li>
 *   <li><b>Transactions:</b> each public method is one transaction. If a check
 *       fails halfway, nothing is saved.</li>
 *   <li><b>Concurrency:</b> every write first locks the trip row. Two requests
 *       on the same trip run one after the other, so two items can never get
 *       the same position.</li>
 * </ul>
 *
 * <p>{@link TripMapper} builds the responses.
 */
@Service
@Transactional
public class TripService {

    /** The end date can be at most this many days after the start date. */
    private static final long MAX_DAYS_AFTER_START = 7;

    private final TripRepository trips;
    private final TripItemRepository items;
    private final UserRepository users;
    private final CityRepository cities;
    private final MatchRepository matches;
    private final HotelRepository hotels;
    private final RestaurantRepository restaurants;
    private final PlaceRepository places;
    private final TripMapper tripMapper;

    public TripService(
        TripRepository trips,
        TripItemRepository items,
        UserRepository users,
        CityRepository cities,
        MatchRepository matches,
        HotelRepository hotels,
        RestaurantRepository restaurants,
        PlaceRepository places,
        TripMapper tripMapper
    ) {
        this.trips = trips;
        this.items = items;
        this.users = users;
        this.cities = cities;
        this.matches = matches;
        this.hotels = hotels;
        this.restaurants = restaurants;
        this.places = places;
        this.tripMapper = tripMapper;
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
        return PageResponse.from(page.map(trip -> tripMapper.toSummary(trip, itemsInOrder(trip), language)));
    }

    /** Returns the full day-by-day view of one of the owner's trips; 404 if it is not theirs. */
    @Transactional(readOnly = true)
    public TripDtos.Detail get(UUID ownerId, UUID tripId, String language) {
        return detail(owned(ownerId, tripId), language);
    }

    /**
     * Changes the fields that were sent; a null field keeps its value.
     *
     * <p>Dates that did not change are not checked again. Otherwise a trip that
     * has already started could not be renamed, because its start is in the past.
     */
    public TripDtos.Detail update(UUID ownerId, UUID tripId, TripRequests.Update request, String language) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        LocalDate newStart = request.startDate() == null ? trip.getStartDate() : request.startDate();
        LocalDate newEnd = request.endDate() == null ? trip.getEndDate() : request.endDate();

        boolean startChanged = !newStart.equals(trip.getStartDate());
        boolean endChanged = !newEnd.equals(trip.getEndDate());
        if (startChanged || endChanged) {
            validateDates(newStart, newEnd);
        }
        if (startChanged) {
            validateStartNotPast(newStart);
        }
        validateItemsStayInside(trip, newStart, newEnd);

        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new BusinessException(ErrorCode.TRIP_TITLE_REQUIRED, "Trip title is required.");
            }
            trip.setTitle(request.title().trim());
        }
        trip.setStartDate(newStart);
        trip.setEndDate(newEnd);
        // No save() is needed: JPA writes the changes of a loaded entity at the end of the transaction.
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
        return tripMapper.toItem(items.save(item), language);
    }

    /**
     * Changes the fields that were sent.
     *
     * <ul>
     *   <li>{@code date}: moves the item to the end of that day.</li>
     *   <li>{@code time}, {@code note}: changed only when present in the request,
     *       because an explicit null means "clear this value".</li>
     *   <li>{@code position}: reorders the item inside its day. It is applied
     *       last, so it counts in the new day when the date changed too.</li>
     * </ul>
     */
    public TripDtos.Item updateItem(
        UUID ownerId,
        UUID tripId,
        UUID itemId,
        TripRequests.UpdateItem request,
        String language
    ) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        TripItem item = itemOf(tripId, itemId);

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
        return tripMapper.toItem(item, language);
    }

    /** Removes an item and renumbers the remaining items of that day. */
    public void removeItem(UUID ownerId, UUID tripId, UUID itemId) {
        ownedForUpdate(ownerId, tripId);
        TripItem item = itemOf(tripId, itemId);
        LocalDate date = item.getDate();
        items.delete(item);
        // Delete in the database now, so the query in renumber() no longer returns the item.
        items.flush();
        renumber(tripId, date);
    }

    /** Loads a visible trip of the owner for reading; 404 otherwise. */
    private Trip owned(UUID ownerId, UUID tripId) {
        return trips.findByIdAndOwnerIdAndDeletedAtIsNull(tripId, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", tripId));
    }

    /** Same as {@link #owned}, but locks the trip row until the end of the transaction. */
    private Trip ownedForUpdate(UUID ownerId, UUID tripId) {
        return trips.findOwnedForUpdate(tripId, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", tripId));
    }

    /** Loads an item of this trip; an item of another trip answers 404. */
    private TripItem itemOf(UUID tripId, UUID itemId) {
        return items.findByIdAndTripId(itemId, tripId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip item", itemId));
    }

    /** The trip's items, ordered by day and then by position. */
    private List<TripItem> itemsInOrder(Trip trip) {
        return items.findByTripIdOrderByDateAscPositionAsc(trip.getId());
    }

    /** Builds the full trip page: the trip, one entry per day and the items of each day. */
    private TripDtos.Detail detail(Trip trip, String language) {
        return tripMapper.toDetail(trip, itemsInOrder(trip), language);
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

    /** Rejects new trip dates that would leave an existing item outside the trip. */
    private void validateItemsStayInside(Trip trip, LocalDate newStart, LocalDate newEnd) {
        for (TripItem item : itemsInOrder(trip)) {
            if (!isWithin(item.getDate(), newStart, newEnd)) {
                throw new BusinessException(ErrorCode.TRIP_ITEM_OUTSIDE_DATES,
                    "The new dates must still include every itinerary item.");
            }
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
     * <p>A row that is not listed (its real-world existence could not be
     * verified) cannot be added, although trips that already saved it keep it.
     *
     * @throws ResourceNotFoundException when the row does not exist or is not listed
     */
    private UUID referencedCityId(TripItemType type, UUID refId) {
        return switch (type) {
            case MATCH -> matches.findById(refId)
                .orElseThrow(() -> new ResourceNotFoundException("Match", refId))
                .getCity().getId();
            case HOTEL -> hotels.findById(refId)
                .filter(Hotel::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", refId))
                .getCity().getId();
            case RESTAURANT -> restaurants.findById(refId)
                .filter(Restaurant::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Restaurant", refId))
                .getCity().getId();
            case PLACE -> places.findById(refId)
                .filter(Place::isListed)
                .orElseThrow(() -> new ResourceNotFoundException("Place", refId))
                .getCity().getId();
            case NOTE -> throw new IllegalArgumentException("A NOTE item has no catalog reference.");
        };
    }

    /** Position for an item appended at the end of a day (= number of items already on it). */
    private int nextPosition(UUID tripId, LocalDate date) {
        return items.findByTripIdAndDateOrderByPositionAsc(tripId, date).size();
    }

    /**
     * Moves an item to the end of another day, then renumbers the day it left.
     *
     * <p>The new position must be computed before the date changes. JPA writes
     * pending changes before each query, so after the change the query would
     * already count this item on the new day and leave a gap.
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
        // Take the item out of its day, put it back at the new index, then number the day again.
        List<TripItem> itemsOfDay = new ArrayList<>(
            items.findByTripIdAndDateOrderByPositionAsc(item.getTrip().getId(), item.getDate()));
        itemsOfDay.removeIf(other -> other.getId().equals(item.getId()));
        int newIndex = Math.min(requested, itemsOfDay.size());
        itemsOfDay.add(newIndex, item);
        assignPositions(itemsOfDay);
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
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }
}
