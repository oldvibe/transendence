package ma.wcupatlas.modules.auth.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.entity.TwoFactorRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TwoFactorRecoveryCodeRepository extends JpaRepository<TwoFactorRecoveryCode, UUID> {
    List<TwoFactorRecoveryCode> findAllByUser_Id(UUID userId);

    void deleteAllByUser_Id(UUID userId);
}
