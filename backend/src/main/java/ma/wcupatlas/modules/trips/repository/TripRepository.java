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
    Page<Trip> findByOwnerIdAndDeletedAtIsNull(UUID ownerId, Pageable pageable);

    @EntityGraph(attributePaths = "city")
    Page<Trip> findByOwnerIdAndCityIdAndDeletedAtIsNull(
        UUID ownerId,
        UUID cityId,
        Pageable pageable
    );

    @EntityGraph(attributePaths = "city")
    Optional<Trip> findByIdAndOwnerIdAndDeletedAtIsNull(UUID id, UUID ownerId);

    /**
     * Same as {@link #findByIdAndOwnerIdAndDeletedAtIsNull} but takes a row lock
     * ({@code SELECT … FOR UPDATE}) so concurrent writes on one trip run one at a time.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Trip t where t.id = :id and t.owner.id = :ownerId and t.deletedAt is null")
    Optional<Trip> findOwnedForUpdate(@Param("id") UUID id, @Param("ownerId") UUID ownerId);

    @EntityGraph(attributePaths = { "owner", "city" })
    @Query("""
        select trip from Trip trip
        where :hidden is null
           or (:hidden = true and trip.deletedAt is not null)
           or (:hidden = false and trip.deletedAt is null)
        """)
    Page<Trip> findForModeration(@Param("hidden") Boolean hidden, Pageable pageable);
}
