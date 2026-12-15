package ma.wcupatlas.modules.user.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByGoogleId(String googleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.id = :userId")
    Optional<User> findByIdForUpdate(@Param("userId") UUID userId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRoles_Name(String roleName);

    long countByRoles_NameAndEnabledTrue(String roleName);

    /** {@code query} is a LIKE pattern part: escape user text with {@code LikePatterns} first. */
    @Query("""
        select user from User user
        where :query = ''
           or lower(user.email) like lower(concat('%', :query, '%')) escape '\\'
           or lower(user.displayName) like lower(concat('%', :query, '%')) escape '\\'
        """)
    Page<User> searchForAdmin(@Param("query") String query, Pageable pageable);
}
