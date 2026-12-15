package ma.wcupatlas.modules.trips;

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
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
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
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), start, start.plusDays(366)), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.TRIP_TOO_LONG);
        LocalDate unsupportedYear = LocalDate.of(300_000, 1, 1);
        assertThatThrownBy(() -> service.create(user, new TripRequests.Create("Trip", UUID.randomUUID(), unsupportedYear, unsupportedYear), "en"))
            .isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.INVALID_DATE);
        verifyNoInteractions(trips);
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
