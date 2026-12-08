package ma.wcupatlas.modules.trips.repository;

import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import ma.wcupatlas.modules.trips.entity.Trip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id and t.owner.id = :ownerId")
    Optional<Trip> findOwnedForUpdate(@Param("id") UUID id, @Param("ownerId") UUID ownerId);
}
