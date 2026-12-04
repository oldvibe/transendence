package ma.wcupatlas.modules.auth.repository;

import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    @Modifying
    @Query("update RefreshToken token set token.revokedAt = :now "
        + "where token.tokenId = :tokenId and token.revokedAt is null and token.expiresAt > :now")
    int revokeIfActive(@Param("tokenId") UUID tokenId, @Param("now") Instant now);
}