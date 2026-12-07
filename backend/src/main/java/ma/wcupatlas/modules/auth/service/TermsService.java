package ma.wcupatlas.modules.auth.service;

import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.auth.entity.TermsAcceptance;
import ma.wcupatlas.modules.auth.repository.TermsAcceptanceRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TermsService {

    private final TermsAcceptanceRepository termsAcceptanceRepository;
    private final UserRepository userRepository;
    private final String currentVersion;

    public TermsService(
        TermsAcceptanceRepository termsAcceptanceRepository,
        UserRepository userRepository,
        @Value("${app.terms.current-version}") String currentVersion
    ) {
        this.termsAcceptanceRepository = termsAcceptanceRepository;
        this.userRepository = userRepository;
        this.currentVersion = currentVersion;
    }

    public String getCurrentVersion() {
        return currentVersion;
    }

    @Transactional
    public void recordAcceptance(UUID userId, String ipAddress) {
        if (termsAcceptanceRepository.existsByUser_IdAndTermsVersion(userId, currentVersion)) {
            return;
        }
        TermsAcceptance acceptance = new TermsAcceptance(
            userRepository.getReferenceById(userId),
            currentVersion,
            Instant.now(),
            ipAddress
        );
        termsAcceptanceRepository.save(acceptance);
    }

    @Transactional(readOnly = true)
    public boolean hasAcceptedLatest(UUID userId) {
        return termsAcceptanceRepository.existsByUser_IdAndTermsVersion(userId, currentVersion);
    }
}
