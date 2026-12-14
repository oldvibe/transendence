package ma.wcupatlas.modules.trips;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.trips.dto.TripDtos;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

/**
 * Item positions must stay contiguous (0, 1, 2, …) per day when an item moves
 * to another day, so later appends and the "move up/down" buttons stay correct.
 */
@SpringBootTest
@Import(PostgresProperties.class)
@Transactional
class TripItemOrderingTest {

    private static final LocalDate DAY_ONE = LocalDate.of(2030, 6, 1);
    private static final LocalDate DAY_TWO = LocalDate.of(2030, 6, 2);

    @Autowired TripService service;
    @Autowired UserRepository users;
    @Autowired CityRepository cities;

    @Test
    void movingAnItemToAnotherDayAppendsItWithoutGapsOrDuplicates() {
        String suffix = UUID.randomUUID().toString();
        User user = new User();
        user.setEmail("ordering-" + suffix + "@example.com");
        user.setPasswordHash("unused");
        user.setDisplayName("Test");
        UUID owner = users.saveAndFlush(user).getId();
        UUID city = cities.saveAndFlush(TestData.city("Ordering", "ordering-" + suffix)).getId();
        UUID trip = service.create(owner, new TripRequests.Create("Trip", city, DAY_ONE, DAY_TWO), "en").id();

        TripDtos.Item first = addNote(owner, trip, DAY_ONE, "first");
        addNote(owner, trip, DAY_ONE, "second");
        addNote(owner, trip, DAY_TWO, "third");

        TripRequests.UpdateItem moveToDayTwo = new TripRequests.UpdateItem();
        moveToDayTwo.setDate(DAY_TWO);
        TripDtos.Item moved = service.updateItem(owner, trip, first.id(), moveToDayTwo, "en");
        assertThat(moved.position()).isEqualTo(1);

        addNote(owner, trip, DAY_TWO, "fourth");

        TripDtos.Detail detail = service.get(owner, trip, "en");
        assertThat(notesWithPositions(detail.days().get(0))).containsExactly("second@0");
        assertThat(notesWithPositions(detail.days().get(1))).containsExactly("third@0", "first@1", "fourth@2");
    }

    private TripDtos.Item addNote(UUID owner, UUID trip, LocalDate date, String note) {
        return service.addItem(owner, trip, new TripRequests.AddItem(TripItemType.NOTE, null, date, null, note), "en");
    }

    private static List<String> notesWithPositions(TripDtos.Day day) {
        return day.items().stream().map(item -> item.note() + "@" + item.position()).toList();
    }
}
