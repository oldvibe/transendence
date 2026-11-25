package ma.wcupatlas.modules.reviews.repository;

import java.util.*;
import ma.wcupatlas.modules.reviews.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Page<Review> findByTargetTypeAndTargetId(
        ReviewTargetType type,
        UUID id,
        Pageable page
    );
    Optional<Review> findByIdAndOwnerId(UUID id, UUID ownerId);
    boolean existsByOwnerIdAndTargetTypeAndTargetId(
        UUID ownerId,
        ReviewTargetType type,
        UUID targetId
    );
}
