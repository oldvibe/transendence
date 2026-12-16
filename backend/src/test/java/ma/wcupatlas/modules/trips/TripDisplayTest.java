package ma.wcupatlas.modules.trips;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslation;
import ma.wcupatlas.modules.catalog.localization.CatalogTranslationRepository;
import ma.wcupatlas.modules.catalog.localization.TranslatableResource;
import ma.wcupatlas.modules.cities.entity.City;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.entity.Hotel;
import ma.wcupatlas.modules.hotels.entity.HotelType;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.entity.Match;
import ma.wcupatlas.modules.matches.entity.MatchStage;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.entity.Place;
import ma.wcupatlas.modules.places.entity.PlaceType;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

/** What the traveller sees for each kind of itinerary item, on the trip page and on the "My trips" card. */
@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class TripDisplayTest {

    private static final LocalDate DAY_ONE = LocalDate.of(2030, 6, 1);
    private static final LocalDate DAY_TWO = LocalDate.of(2030, 6, 2);
    private static final Instant KICKOFF = Instant.parse("2030-06-01T18:00:00Z");

    @Autowired TripService service;
    @Autowired UserRepository users;
    @Autowired CityRepository cities;
    @Autowired MatchRepository matches;
    @Autowired HotelRepository hotels;
    @Autowired PlaceRepository places;
    @Autowired CatalogTranslationRepository translations;

    private UUID owner;
    private City city;
    private UUID trip;

    @BeforeEach
    void createTrip() {
        String suffix = UUID.randomUUID().toString();
        User user = new User();
        user.setEmail("display-" + suffix + "@example.com");
        user.setPasswordHash("unused");
        user.setDisplayName("Test");
        owner = users.saveAndFlush(user).getId();
        city = TestData.city("Test City", "display-" + suffix);
        city.setStadiumName("Test Stadium");
        city = cities.saveAndFlush(city);
        trip = service.create(owner, new TripRequests.Create("Trip", city.getId(), DAY_ONE, DAY_TWO), "en").id();
    }

    @Test
    void eachItemShowsWhatItPointsTo() {
        Match match = saveMatch();
        Hotel hotel = saveHotel("Test Hotel");
        Place place = TestData.place(city, "Test Place", PlaceType.FAN_ZONE);
        place.setAddress("Place street");
        place.setImageUrl("place.webp");
        place = places.saveAndFlush(place);

        TripDtos.Item matchItem = add(TripItemType.MATCH, match.getId(), DAY_ONE);
        TripDtos.Item hotelItem = add(TripItemType.HOTEL, hotel.getId(), DAY_ONE);
        TripDtos.Item placeItem = add(TripItemType.PLACE, place.getId(), DAY_TWO);
        TripDtos.Item noteItem = service.addItem(
            owner, trip, new TripRequests.AddItem(TripItemType.NOTE, null, DAY_TWO, null, "  Buy water  "), "en");

        assertDisplay(matchItem, "Morocco vs Spain", "Test Stadium", null, null);
        assertDisplay(hotelItem, "Test Hotel", "Hotel street", "hotel.webp", null);
        assertDisplay(placeItem, "Test Place", "Place street", "place.webp", "FAN_ZONE");
        assertDisplay(noteItem, "Note", null, null, null);
        assertThat(noteItem.note()).isEqualTo("Buy water");

        TripDtos.Detail detail = service.get(owner, trip, "en");
        assertThat(detail.days()).extracting(TripDtos.Day::date).containsExactly(DAY_ONE, DAY_TWO);
        assertThat(detail.days().get(0).items()).containsExactly(matchItem, hotelItem);
        assertThat(detail.days().get(1).items()).containsExactly(placeItem, noteItem);
    }

    @Test
    void theCardShowsTheFirstMatchTheFirstHotelAndTheItemCount() {
        Match match = saveMatch();
        translate(TranslatableResource.CITY, city.getId(), "Ville", "Stade");
        Hotel first = saveHotel("First Hotel");
        translate(TranslatableResource.HOTEL, first.getId(), "Premier hôtel", null);
        add(TripItemType.HOTEL, saveHotel("Second Hotel").getId(), DAY_TWO);
        add(TripItemType.HOTEL, first.getId(), DAY_ONE);
        add(TripItemType.MATCH, match.getId(), DAY_TWO);

        TripDtos.Summary card = service.list(owner, city.getId(), PageRequest.of(0, 20), "fr").content().get(0);

        assertThat(card.cityName()).isEqualTo("Ville");
        assertThat(card.hotelName()).isEqualTo("Premier hôtel");
        assertThat(card.itemCount()).isEqualTo(3);
        assertThat(card.nextMatch())
            .isEqualTo(new TripDtos.NextMatch(match.getId(), "Morocco", "Spain", KICKOFF, "Stade"));
    }

    @Test
    void anItemWhoseCatalogRowWasDeletedStaysAsAPlainEntry() {
        Hotel hotel = saveHotel("Gone Hotel");
        add(TripItemType.HOTEL, hotel.getId(), DAY_ONE);
        hotels.delete(hotel);
        hotels.flush();

        assertDisplay(service.get(owner, trip, "en").days().get(0).items().get(0), "Note", null, null, null);
        TripDtos.Summary card = service.list(owner, null, PageRequest.of(0, 20), "en").content().get(0);
        assertThat(card.hotelName()).isNull();
        assertThat(card.itemCount()).isEqualTo(1);
    }

    @Test
    void aPositionPastTheEndPlacesTheItemLastAndANegativeOneIsRefused() {
        TripDtos.Item first = note("first");
        note("second");
        note("third");

        TripRequests.UpdateItem toTheEnd = new TripRequests.UpdateItem();
        toTheEnd.setPosition(99);
        assertThat(service.updateItem(owner, trip, first.id(), toTheEnd, "en").position()).isEqualTo(2);
        assertThat(service.get(owner, trip, "en").days().get(0).items())
            .extracting(TripDtos.Item::note).containsExactly("second", "third", "first");

        TripRequests.UpdateItem negative = new TripRequests.UpdateItem();
        negative.setPosition(-1);
        assertThatThrownBy(() -> service.updateItem(owner, trip, first.id(), negative, "en"))
            .extracting("code").isEqualTo(ErrorCode.INVALID_SORT);
    }

    @Test
    void newDatesMustKeepEveryItemAndATitleCannotBeBlank() {
        add(TripItemType.HOTEL, saveHotel("Test Hotel").getId(), DAY_TWO);

        assertThatThrownBy(() -> service.update(owner, trip, new TripRequests.Update(null, null, DAY_ONE), "en"))
            .extracting("code").isEqualTo(ErrorCode.TRIP_ITEM_OUTSIDE_DATES);
        assertThatThrownBy(() -> service.update(owner, trip, new TripRequests.Update("  ", null, null), "en"))
            .extracting("code").isEqualTo(ErrorCode.TRIP_TITLE_REQUIRED);
        assertThat(service.update(owner, trip, new TripRequests.Update(" New ", null, null), "en").title())
            .isEqualTo("New");
    }

    @Test
    void aCatalogItemNeedsALinkToAnExistingRow() {
        assertThatThrownBy(() -> add(TripItemType.HOTEL, null, DAY_ONE))
            .extracting("code").isEqualTo(ErrorCode.TRIP_ITEM_LINK_REQUIRED);
        for (TripItemType type : List.of(
                TripItemType.MATCH, TripItemType.HOTEL, TripItemType.RESTAURANT, TripItemType.PLACE)) {
            assertThatThrownBy(() -> add(type, UUID.randomUUID(), DAY_ONE))
                .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    private static void assertDisplay(
            TripDtos.Item item, String title, String subtitle, String imageUrl, String placeType) {
        assertThat(item.title()).isEqualTo(title);
        assertThat(item.subtitle()).isEqualTo(subtitle);
        assertThat(item.imageUrl()).isEqualTo(imageUrl);
        assertThat(item.placeType()).isEqualTo(placeType);
    }

    private TripDtos.Item add(TripItemType type, UUID refId, LocalDate date) {
        return service.addItem(owner, trip, new TripRequests.AddItem(type, refId, date, null, null), "en");
    }

    private TripDtos.Item note(String text) {
        return service.addItem(
            owner, trip, new TripRequests.AddItem(TripItemType.NOTE, null, DAY_ONE, null, text), "en");
    }

    /** A match with the older free-text team names, which have no team reference. */
    private Match saveMatch() {
        Match match = TestData.match(city, "T-" + UUID.randomUUID(), KICKOFF, MatchStage.GROUP_STAGE);
        match.setHomeTeam("Morocco");
        match.setAwayTeam("Spain");
        return matches.saveAndFlush(match);
    }

    private Hotel saveHotel(String name) {
        Hotel hotel = TestData.hotel(city, name, HotelType.HOTEL, 3, "100", "4", "1");
        hotel.setAddress("Hotel street");
        hotel.setImageUrl("hotel.webp");
        return hotels.saveAndFlush(hotel);
    }

    private void translate(TranslatableResource type, UUID id, String name, String stadiumName) {
        CatalogTranslation translation = new CatalogTranslation();
        translation.setResourceType(type);
        translation.setResourceId(id);
        translation.setLanguage("fr");
        translation.setName(name);
        translation.setStadiumName(stadiumName);
        translations.saveAndFlush(translation);
    }
}
