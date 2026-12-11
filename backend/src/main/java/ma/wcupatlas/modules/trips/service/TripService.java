package ma.wcupatlas.modules.trips.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.restaurants.entity.Restaurant;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.*;
import ma.wcupatlas.modules.trips.repository.TripItemRepository;
import ma.wcupatlas.modules.trips.repository.TripRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TripService {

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

    public TripDtos.Detail create(UUID ownerId, TripRequests.Create request, String language) {
        validateDates(request.startDate(), request.endDate());
        User owner = users
            .findById(ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("User", ownerId));
        City city = cities
            .findById(request.cityId())
            .orElseThrow(() ->
                new ResourceNotFoundException("City", request.cityId())
            );
        Trip trip = new Trip();
        trip.setOwner(owner);
        trip.setCity(city);
        trip.setTitle(request.title().trim());
        trip.setStartDate(request.startDate());
        trip.setEndDate(request.endDate());
        return detail(trips.save(trip), language);
    }

    @Transactional(readOnly = true)
    public PageResponse<TripDtos.Summary> list(
        UUID ownerId,
        UUID cityId,
        Pageable pageable,
        String language
    ) {
        Page<Trip> page =
            cityId == null
                ? trips.findByOwnerIdAndDeletedAtIsNull(ownerId, pageable)
                : trips.findByOwnerIdAndCityIdAndDeletedAtIsNull(ownerId, cityId, pageable);
        return PageResponse.from(page.map(trip -> summary(trip, language)));
    }

    @Transactional(readOnly = true)
    public TripDtos.Detail get(UUID ownerId, UUID id, String language) {
        return detail(owned(ownerId, id), language);
    }

    public TripDtos.Detail update(
        UUID ownerId,
        UUID id,
        TripRequests.Update request,
        String language
    ) {
        Trip trip = ownedForUpdate(ownerId, id);
        LocalDate start =
            request.startDate() == null
                ? trip.getStartDate()
                : request.startDate();
        LocalDate end =
            request.endDate() == null ? trip.getEndDate() : request.endDate();
        validateDates(start, end);
        if (
            !items
                .findByTripIdOrderByDateAscPositionAsc(id)
                .stream()
                .allMatch(
                    item ->
                        !item.getDate().isBefore(start) &&
                        !item.getDate().isAfter(end)
                )
        ) throw new BusinessException(
            ErrorCode.TRIP_ITEM_OUTSIDE_DATES,
            "dates: cannot exclude existing itinerary items"
        );
        if (request.title() != null) {
            if (request.title().isBlank()) throw new BusinessException(
                ErrorCode.TRIP_TITLE_REQUIRED,
                "Trip title is required."
            );
            trip.setTitle(request.title().trim());
        }
        trip.setStartDate(start);
        trip.setEndDate(end);
        return detail(trip, language);
    }

    public void delete(UUID ownerId, UUID id) {
        trips.delete(ownedForUpdate(ownerId, id));
    }

    public TripDtos.Item addItem(
        UUID ownerId,
        UUID tripId,
        TripRequests.AddItem request,
        String language
    ) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        validateItemRequest(
            trip,
            request.type(),
            request.refId(),
            request.date()
        );
        TripItem item = new TripItem();
        item.setTrip(trip);
        item.setType(request.type());
        item.setRefId(request.refId());
        item.setDate(request.date());
        item.setTime(request.time());
        item.setNote(blankToNull(request.note()));
        item.setPosition(
            items
                .findByTripIdAndDateOrderByPositionAsc(tripId, request.date())
                .size()
        );
        return itemDto(items.save(item), language);
    }

    public TripDtos.Item updateItem(
        UUID ownerId,
        UUID tripId,
        UUID itemId,
        TripRequests.UpdateItem request,
        String language
    ) {
        Trip trip = ownedForUpdate(ownerId, tripId);
        TripItem item = items
            .findByIdAndTripId(itemId, tripId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Trip item", itemId)
            );
        LocalDate date =
            request.date() == null ? item.getDate() : request.date();
        validateItemDate(trip, date);
        if (request.date() != null && !request.date().equals(item.getDate())) {
            LocalDate previousDate = item.getDate();
            item.setDate(date);
            item.setPosition(
                items.findByTripIdAndDateOrderByPositionAsc(tripId, date).size()
            );
            renumber(tripId, previousDate);
        }
        if (request.timePresent()) item.setTime(request.time());
        if (request.notePresent()) item.setNote(blankToNull(request.note()));
        if (request.position() != null) move(item, request.position());
        return itemDto(item, language);
    }

    public void removeItem(UUID ownerId, UUID tripId, UUID itemId) {
        ownedForUpdate(ownerId, tripId);
        TripItem item = items
            .findByIdAndTripId(itemId, tripId)
            .orElseThrow(() ->
                new ResourceNotFoundException("Trip item", itemId)
            );
        LocalDate date = item.getDate();
        items.delete(item);
        items.flush();
        renumber(tripId, date);
    }

    private Trip owned(UUID ownerId, UUID id) {
        return trips
            .findByIdAndOwnerIdAndDeletedAtIsNull(id, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", id));
    }

    private Trip ownedForUpdate(UUID ownerId, UUID id) {
        return trips.findOwnedForUpdate(id, ownerId)
            .orElseThrow(() -> new ResourceNotFoundException("Trip", id));
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) throw new BusinessException(
            ErrorCode.INVALID_TRIP_DATES,
            "The end date must be on or after the start date."
        );
        if (ChronoUnit.DAYS.between(start, end) >= 366) throw new BusinessException(
            ErrorCode.TRIP_TOO_LONG,
            "Choose a trip that is 366 days or shorter."
        );
    }

    private void validateItemDate(Trip trip, LocalDate date) {
        if (
            date.isBefore(trip.getStartDate()) ||
            date.isAfter(trip.getEndDate())
        ) throw new BusinessException(
            ErrorCode.TRIP_ITEM_OUTSIDE_DATES,
            "Choose a date within the trip."
        );
    }

    private void validateItemRequest(
        Trip trip,
        TripItemType type,
        UUID refId,
        LocalDate date
    ) {
        validateItemDate(trip, date);
        if (type == TripItemType.NOTE) {
            if (refId != null) throw new BusinessException(
                ErrorCode.NOTE_WITH_LINKED_ITEM,
                "A note doesn't need a linked item."
            );
            return;
        }
        if (refId == null) throw new BusinessException(
            ErrorCode.TRIP_ITEM_LINK_REQUIRED,
            "Choose an item to add to this trip."
        );
        UUID cityId = trip.getCity().getId();
        boolean same = switch (type) {
            case MATCH -> matches
                .findById(refId)
                .map(x -> x.getCity().getId().equals(cityId))
                .orElseThrow(() ->
                    new ResourceNotFoundException("Match", refId)
                );
            case HOTEL -> hotels
                .findById(refId)
                .map(x -> x.getCity().getId().equals(cityId))
                .orElseThrow(() ->
                    new ResourceNotFoundException("Hotel", refId)
                );
            case RESTAURANT -> restaurants
                .findById(refId)
                .map(x -> x.getCity().getId().equals(cityId))
                .orElseThrow(() ->
                    new ResourceNotFoundException("Restaurant", refId)
                );
            case PLACE -> places
                .findById(refId)
                .map(x -> x.getCity().getId().equals(cityId))
                .orElseThrow(() ->
                    new ResourceNotFoundException("Place", refId)
                );
            case NOTE -> true;
        };
        if (!same) throw new BusinessException(
            ErrorCode.TRIP_ITEM_FROM_OTHER_CITY,
            "Choose an item from the city for this trip."
        );
    }

    private TripDtos.Summary summary(Trip trip, String language) {
        List<TripItem> all = items.findByTripIdOrderByDateAscPositionAsc(
            trip.getId()
        );
        TripDtos.NextMatch next = null;
        String hotel = null;
        for (TripItem item : all) {
            if (item.getType() == TripItemType.MATCH && next == null) {
                Match m = matches.findById(item.getRefId()).orElse(null);
                if (m != null) next = new TripDtos.NextMatch(
                    m.getId(),
                    teamName(m.getHomeTeamReference(), m.getHomeTeam(), language),
                    teamName(m.getAwayTeamReference(), m.getAwayTeam(), language),
                    m.getKickoffAt(),
                    stadiumName(m.getCity(), language)
                );
            }
            if (item.getType() == TripItemType.HOTEL && hotel == null) hotel =
                hotels
                    .findById(item.getRefId())
                    .map(h -> translatedName(TranslatableResource.HOTEL, h.getId(), h.getName(), language))
                    .orElse(null);
        }
        return new TripDtos.Summary(
            trip.getId(),
            trip.getTitle(),
            trip.getCity().getId(),
            translatedName(TranslatableResource.CITY, trip.getCity().getId(), trip.getCity().getName(), language),
            trip.getStartDate(),
            trip.getEndDate(),
            next,
            hotel,
            all.size()
        );
    }

    private TripDtos.Detail detail(Trip trip, String language) {
        Map<LocalDate, List<TripDtos.Item>> map = new LinkedHashMap<>();
        for (
            LocalDate d = trip.getStartDate();
            !d.isAfter(trip.getEndDate());
            d = d.plusDays(1)
        ) { map.put(d, new ArrayList<>()); if (d.equals(trip.getEndDate())) break; }
        for (TripItem item : items.findByTripIdOrderByDateAscPositionAsc(
            trip.getId()
        ))
            map.get(item.getDate()).add(itemDto(item, language));
        return new TripDtos.Detail(
            trip.getId(),
            trip.getTitle(),
            trip.getCity().getId(),
            translatedName(TranslatableResource.CITY, trip.getCity().getId(), trip.getCity().getName(), language),
            trip.getStartDate(),
            trip.getEndDate(),
            map
                .entrySet()
                .stream()
                .map(e -> new TripDtos.Day(e.getKey(), e.getValue()))
                .toList(),
            trip.getUpdatedAt()
        );
    }

    private TripDtos.Item itemDto(TripItem item, String language) {
        String title = "Note",
            sub = null,
            image = null,
            placeType = null;
        if (item.getType() == TripItemType.MATCH) {
            Match x = matches.findById(item.getRefId()).orElse(null);
            if (x != null) {
                title = teamName(x.getHomeTeamReference(), x.getHomeTeam(), language) + " vs " + teamName(x.getAwayTeamReference(), x.getAwayTeam(), language);
                sub = stadiumName(x.getCity(), language);
            }
        } else if (item.getType() == TripItemType.HOTEL) {
            Hotel x = hotels.findById(item.getRefId()).orElse(null);
            if (x != null) {
                title = translatedName(TranslatableResource.HOTEL, x.getId(), x.getName(), language);
                sub = x.getAddress();
                image = x.getImageUrl();
            }
        } else if (item.getType() == TripItemType.RESTAURANT) {
            Restaurant x = restaurants.findById(item.getRefId()).orElse(null);
            if (x != null) {
                title = translatedName(TranslatableResource.RESTAURANT, x.getId(), x.getName(), language);
                sub = x.getAddress();
                image = x.getImageUrl();
            }
        } else if (item.getType() == TripItemType.PLACE) {
            Place x = places.findById(item.getRefId()).orElse(null);
            if (x != null) {
                title = translatedName(TranslatableResource.PLACE, x.getId(), x.getName(), language);
                sub = x.getAddress();
                image = x.getImageUrl();
                placeType = x.getType().name();
            }
        }
        return new TripDtos.Item(
            item.getId(),
            item.getType(),
            item.getRefId(),
            title,
            sub,
            image,
            placeType,
            item.getDate(),
            item.getTime(),
            item.getPosition(),
            item.getNote()
        );
    }

    private String translatedName(TranslatableResource type, UUID id, String fallback, String language) {
        CatalogTranslation translation = localization.forResources(type, List.of(id), language).get(id);
        return translation == null ? fallback : translation.nameOr(fallback);
    }

    private String stadiumName(City city, String language) {
        CatalogTranslation translation = localization.forResources(TranslatableResource.CITY, List.of(city.getId()), language).get(city.getId());
        return translation == null ? city.getStadiumName() : translation.stadiumNameOr(city.getStadiumName());
    }

    private String teamName(ma.wcupatlas.modules.matches.entity.Team team, String fallback, String language) {
        return team == null ? fallback : translatedName(TranslatableResource.TEAM, team.getId(), team.getName(), language);
    }

    private void move(TripItem item, int requested) {
        if (requested < 0) throw new BusinessException(
            ErrorCode.INVALID_SORT,
            "Choose a position of zero or higher."
        );
        List<TripItem> day = new ArrayList<>(
            items.findByTripIdAndDateOrderByPositionAsc(
                item.getTrip().getId(),
                item.getDate()
            )
        );
        day.removeIf(x -> x.getId().equals(item.getId()));
        day.add(Math.min(requested, day.size()), item);
        for (int i = 0; i < day.size(); i++) day.get(i).setPosition(i);
    }

    private void renumber(UUID tripId, LocalDate date) {
        List<TripItem> day = items.findByTripIdAndDateOrderByPositionAsc(
            tripId,
            date
        );
        for (int i = 0; i < day.size(); i++) day.get(i).setPosition(i);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
