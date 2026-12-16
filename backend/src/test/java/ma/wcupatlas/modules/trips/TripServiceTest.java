package ma.wcupatlas.modules.trips;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.trips.dto.TripRequests;
import ma.wcupatlas.modules.trips.entity.Trip;
import ma.wcupatlas.modules.trips.entity.TripItemType;
import ma.wcupatlas.modules.trips.repository.TripItemRepository;
import ma.wcupatlas.modules.trips.repository.TripRepository;
import ma.wcupatlas.modules.trips.service.TripService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.date.CalendarDates;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.modules.TestData;
import org.junit.jupiter.api.Test;

class TripServiceTest {
    private final TripRepository trips = mock(TripRepository.class);
    private final TripItemRepository items = mock(TripItemRepository.class);
    private final TripService service = new TripService(trips, items, mock(UserRepository.class),
        mock(CityRepository.class), mock(MatchRepository.class), mock(HotelRepository.class),
        mock(RestaurantRepository.class), mock(PlaceRepository.class), mock(ma.wcupatlas.modules.catalog.localization.CatalogLocalizationService.class));
    private final UUID user = UUID.randomUUID();
    private final UUID tripId = UUID.randomUUID();

    @Test
    void anotherUsersTripIsNotFound() {
        when(trips.findByIdAndOwnerIdAndDeletedAtIsNull(tripId, user)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(user, tripId, "en")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void rejectsReversedAndUnboundedTripDatesBeforeSaving() {
        LocalDate start = LocalDate.of(2030, 6, 1);
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), start, start.minusDays(1)), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.INVALID_TRIP_DATES);
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), start, start.plusDays(8)), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.TRIP_TOO_LONG);
        LocalDate unsupportedYear = LocalDate.of(300_000, 1, 1);
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), unsupportedYear, unsupportedYear), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.INVALID_DATE);
        verifyNoInteractions(trips);
    }

    @Test
    void aNewTripStartsTodayOrLater() {
        LocalDate today = CalendarDates.todayInMorocco();
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), today.minusDays(1), today), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.TRIP_START_IN_PAST);
        verifyNoInteractions(trips);
        // Today passes the date rules: the next check, the owner, is the one that fails.
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), today, today.plusDays(7)), "en"))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void aStartedOrOldLongTripCanBeRenamedButNotMovedOutsideTheRules() {
        LocalDate today = CalendarDates.todayInMorocco();
        Trip trip = new Trip();
        trip.setCity(TestData.withId(TestData.city("Rabat", "rabat"), UUID.randomUUID()));
        trip.setTitle("Old");
        trip.setStartDate(today.minusDays(3));
        trip.setEndDate(today.plusDays(20));
        when(trips.findOwnedForUpdate(tripId, user)).thenReturn(Optional.of(trip));

        // The edit form always sends the dates, even when only the title changed.
        service.update(user, tripId, new TripRequests.Update("New", trip.getStartDate(), trip.getEndDate()), "en");
        assertThat(trip.getTitle()).isEqualTo("New");

        assertThatThrownBy(() -> service.update(user, tripId, new TripRequests.Update(null, null, today.plusDays(19)), "en"))
            .extracting("code").isEqualTo(ErrorCode.TRIP_TOO_LONG);
        assertThatThrownBy(() -> service.update(user, tripId, new TripRequests.Update(null, today.minusDays(1), today), "en"))
            .extracting("code").isEqualTo(ErrorCode.TRIP_START_IN_PAST);

        service.update(user, tripId, new TripRequests.Update(null, null, today.plusDays(3)), "en");
        assertThat(trip.getEndDate()).isEqualTo(today.plusDays(3));
    }

    @Test
    void rejectsItemOutsideTripAndNoteWithReference() {
        Trip trip = new Trip();
        trip.setStartDate(LocalDate.of(2030, 6, 1));
        trip.setEndDate(LocalDate.of(2030, 6, 5));
        when(trips.findOwnedForUpdate(tripId, user)).thenReturn(Optional.of(trip));
        assertThatThrownBy(() -> service.addItem(user, tripId, new TripRequests.AddItem(TripItemType.NOTE, null, LocalDate.of(2030, 6, 6), null, null), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.TRIP_ITEM_OUTSIDE_DATES);
        assertThatThrownBy(() -> service.addItem(user, tripId, new TripRequests.AddItem(TripItemType.NOTE, UUID.randomUUID(), LocalDate.of(2030, 6, 2), null, null), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.NOTE_WITH_LINKED_ITEM);
        verifyNoInteractions(items);
    }
}
