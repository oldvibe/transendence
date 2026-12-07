package ma.wcupatlas.modules.auth.repository;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.entity.TermsAcceptance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TermsAcceptanceRepository extends JpaRepository<TermsAcceptance, UUID> {
    boolean existsByUser_IdAndTermsVersion(UUID userId, String termsVersion);

    List<TermsAcceptance> findAllByUser_Id(UUID userId);
}
