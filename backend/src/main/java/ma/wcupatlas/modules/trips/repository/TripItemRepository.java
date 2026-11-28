package ma.wcupatlas.modules.trips.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.TripItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripItemRepository extends JpaRepository<TripItem, UUID> {

    List<TripItem> findByTripIdOrderByDateAscPositionAsc(UUID tripId);
    // LIST<TripItem> findByTripIdAndTypeOrderByDateAscPositionAsc(int result, String type);
    List<TripItem> findByTripIdAndDateOrderByPositionAsc(
        UUID tripId,
        LocalDate date
    );
    Optional<TripItem> findByIdAndTripId(UUID id, UUID tripId);
    long countByTripId(UUID tripId);
}
