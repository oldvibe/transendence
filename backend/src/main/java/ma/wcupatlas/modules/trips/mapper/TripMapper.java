package ma.wcupatlas.modules.trips.mapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.entity.City;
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
import ma.wcupatlas.modules.trips.entity.Trip;
import ma.wcupatlas.modules.trips.entity.TripItem;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import org.springframework.stereotype.Component;

/**
 * Trip and trip item entities → DTOs, with names in the requested language.
 *
 * <p>The other mappers of the catalog are static because the entity holds
 * everything they need. This one is a Spring bean because a {@link TripItem}
 * only stores the id of its hotel, match, restaurant or place: the name and the
 * image must be read from the catalog.
 *
 * <p>Called by {@code TripService} inside its transaction, because the trip's
 * city is loaded lazily.
 */
@Component
public class TripMapper {

    private static final String NOTE_TITLE = "Note";

    private final MatchRepository matches;
    private final HotelRepository hotels;
    private final RestaurantRepository restaurants;
    private final PlaceRepository places;
    private final CatalogLocalizationService localization;

    public TripMapper(
        MatchRepository matches,
        HotelRepository hotels,
        RestaurantRepository restaurants,
        PlaceRepository places,
        CatalogLocalizationService localization
    ) {
        this.matches = matches;
        this.hotels = hotels;
        this.restaurants = restaurants;
        this.places = places;
        this.localization = localization;
    }

    public TripDtos.Detail toDetail(Trip trip, List<TripItem> items, String language) {
        Map<LocalDate, List<TripDtos.Item>> itemsByDay = emptyDays(trip.getStartDate(), trip.getEndDate());
        for (TripItem item : items) {
            itemsByDay.get(item.getDate()).add(toItem(item, language));
        }

        List<TripDtos.Day> days = new ArrayList<>();
        for (Map.Entry<LocalDate, List<TripDtos.Item>> day : itemsByDay.entrySet()) {
            days.add(new TripDtos.Day(day.getKey(), day.getValue()));
        }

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

    public TripDtos.Summary toSummary(Trip trip, List<TripItem> items, String language) {
        return new TripDtos.Summary(
            trip.getId(),
            trip.getTitle(),
            trip.getCity().getId(),
            cityName(trip.getCity(), language),
            trip.getStartDate(),
            trip.getEndDate(),
            firstMatch(items, language),
            firstHotelName(items, language),
            items.size()
        );
    }

    public TripDtos.Item toItem(TripItem item, String language) {
        ItemDisplay display = display(item, language);
        return new TripDtos.Item(
            item.getId(),
            item.getType(),
            item.getRefId(),
            display.title(),
            display.subtitle(),
            display.imageUrl(),
            display.placeType(),
            item.getDate(),
            item.getTime(),
            item.getPosition(),
            item.getNote()
        );
    }

    private static Map<LocalDate, List<TripDtos.Item>> emptyDays(LocalDate start, LocalDate end) {
        Map<LocalDate, List<TripDtos.Item>> days = new LinkedHashMap<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            days.put(date, new ArrayList<>());
        }
        return days;
    }

    private TripDtos.NextMatch firstMatch(List<TripItem> items, String language) {
        for (TripItem item : items) {
            if (item.getType() == TripItemType.MATCH) {
                Match match = matches.findById(item.getRefId()).orElse(null);
                if (match != null) {
                    return new TripDtos.NextMatch(
                        match.getId(),
                        homeTeamName(match, language),
                        awayTeamName(match, language),
                        match.getKickoffAt(),
                        stadiumName(match.getCity(), language)
                    );
                }
            }
        }
        return null;
    }

    private String firstHotelName(List<TripItem> items, String language) {
        for (TripItem item : items) {
            if (item.getType() == TripItemType.HOTEL) {
                Hotel hotel = hotels.findById(item.getRefId()).orElse(null);
                if (hotel != null) {
                    return hotelName(hotel, language);
                }
            }
        }
        return null;
    }

    private record ItemDisplay(String title, String subtitle, String imageUrl, String placeType) {

        private static final ItemDisplay NOTE = new ItemDisplay(NOTE_TITLE, null, null, null);
    }

    private ItemDisplay display(TripItem item, String language) {
        UUID refId = item.getRefId();
        return switch (item.getType()) {
            case MATCH -> matches.findById(refId)
                .map(match -> matchDisplay(match, language))
                .orElse(ItemDisplay.NOTE);
            case HOTEL -> hotels.findById(refId)
                .map(hotel -> hotelDisplay(hotel, language))
                .orElse(ItemDisplay.NOTE);
            case RESTAURANT -> restaurants.findById(refId)
                .map(restaurant -> restaurantDisplay(restaurant, language))
                .orElse(ItemDisplay.NOTE);
            case PLACE -> places.findById(refId)
                .map(place -> placeDisplay(place, language))
                .orElse(ItemDisplay.NOTE);
            case NOTE -> ItemDisplay.NOTE;
        };
    }

    private ItemDisplay matchDisplay(Match match, String language) {
        String title = homeTeamName(match, language) + " vs " + awayTeamName(match, language);
        return new ItemDisplay(title, stadiumName(match.getCity(), language), null, null);
    }

    private ItemDisplay hotelDisplay(Hotel hotel, String language) {
        return new ItemDisplay(hotelName(hotel, language), hotel.getAddress(), hotel.getImageUrl(), null);
    }

    private ItemDisplay restaurantDisplay(Restaurant restaurant, String language) {
        String name = translatedName(
            TranslatableResource.RESTAURANT, restaurant.getId(), restaurant.getName(), language);
        return new ItemDisplay(name, restaurant.getAddress(), restaurant.getImageUrl(), null);
    }

    private ItemDisplay placeDisplay(Place place, String language) {
        String name = translatedName(TranslatableResource.PLACE, place.getId(), place.getName(), language);
        return new ItemDisplay(name, place.getAddress(), place.getImageUrl(), place.getType().name());
    }

    private String homeTeamName(Match match, String language) {
        return teamName(match.getHomeTeamReference(), match.getHomeTeam(), language);
    }

    private String awayTeamName(Match match, String language) {
        return teamName(match.getAwayTeamReference(), match.getAwayTeam(), language);
    }

    private String teamName(Team team, String storedName, String language) {
        if (team == null) {
            return storedName;
        }
        return translatedName(TranslatableResource.TEAM, team.getId(), team.getName(), language);
    }

    private String hotelName(Hotel hotel, String language) {
        return translatedName(TranslatableResource.HOTEL, hotel.getId(), hotel.getName(), language);
    }

    private String cityName(City city, String language) {
        return translatedName(TranslatableResource.CITY, city.getId(), city.getName(), language);
    }

    private String stadiumName(City city, String language) {
        CatalogTranslation translation = localization.forResource(TranslatableResource.CITY, city.getId(), language);
        return CatalogTranslation.stadiumNameOr(translation, city.getStadiumName());
    }

    private String translatedName(TranslatableResource type, UUID id, String englishName, String language) {
        CatalogTranslation translation = localization.forResource(type, id, language);
        return CatalogTranslation.nameOr(translation, englishName);
    }
}
