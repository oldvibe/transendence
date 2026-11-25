package ma.wcupatlas.modules.trips.repository;

import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.Trip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripRepository extends JpaRepository<Trip, UUID> {
    @EntityGraph(attributePaths = "city")
    Page<Trip> findByOwnerId(UUID ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "city")
    Page<Trip> findByOwnerIdAndCityId(
        UUID ownerId,
        UUID cityId,
        Pageable pageable
    );

    @EntityGraph(attributePaths = "city")
    Optional<Trip> findByIdAndOwnerId(UUID id, UUID ownerId);
}
