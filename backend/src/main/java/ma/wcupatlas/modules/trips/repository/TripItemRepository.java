package ma.wcupatlas.modules.trips.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.TripItem;
import org.springframework.data.jpa.repository.JpaRepository;

/** Trip item queries; callers lock the parent trip before changing positions. */
public interface TripItemRepository extends JpaRepository<TripItem, UUID> {

    /** All items of a trip in itinerary order (by day, then position). */
    List<TripItem> findByTripIdOrderByDateAscPositionAsc(UUID tripId);

    /** Items of one trip day in position order. */
    List<TripItem> findByTripIdAndDateOrderByPositionAsc(
        UUID tripId,
        LocalDate date
    );

    /** One item, only when it belongs to the given trip (prevents cross-trip access). */
    Optional<TripItem> findByIdAndTripId(UUID id, UUID tripId);
}
