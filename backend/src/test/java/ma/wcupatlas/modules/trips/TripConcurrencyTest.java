package ma.wcupatlas.modules.trips;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import ma.wcupatlas.modules.trips.repository.TripItemRepository;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgresProperties.class)
class TripConcurrencyTest {
    @Autowired TripService service;
    @Autowired TripItemRepository items;
    @Autowired UserRepository users;
    @Autowired CityRepository cities;

    @Test
    void simultaneousAddsAssignDistinctPositions() throws Exception {
        String suffix = UUID.randomUUID().toString();
        User user = new User();
        user.setEmail("concurrent-" + suffix + "@example.com");
        user.setPasswordHash("unused");
        user.setDisplayName("Test");
        UUID owner = users.saveAndFlush(user).getId();
        UUID city = cities.saveAndFlush(TestData.city("Concurrency", "concurrency-" + suffix)).getId();
        LocalDate date = LocalDate.of(2030, 6, 1);
        UUID trip = service.create(owner, new TripRequests.Create("Trip", city, date, date), "en").id();
        var executor = Executors.newFixedThreadPool(6);
        var ready = new CountDownLatch(6);
        var start = new CountDownLatch(1);
        try {
            var futures = java.util.stream.IntStream.range(0, 6).mapToObj(index -> executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("start timeout");
                return service.addItem(owner, trip, new TripRequests.AddItem(TripItemType.NOTE, null, date, null, "Note " + index), "en");
            })).toList();
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (var future : futures) future.get(30, TimeUnit.SECONDS);
            List<Integer> positions = items.findByTripIdAndDateOrderByPositionAsc(trip, date).stream().map(item -> item.getPosition()).toList();
            assertThat(positions).containsExactly(0, 1, 2, 3, 4, 5);
        } finally {
            start.countDown();
            executor.shutdownNow();
            items.deleteAll(items.findByTripIdOrderByDateAscPositionAsc(trip));
            service.delete(owner, trip);
            users.deleteById(owner);
            cities.deleteById(city);
        }
    }
}
