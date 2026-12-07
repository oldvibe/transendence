package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.auth.entity.TermsAcceptance;
import ma.wcupatlas.modules.auth.repository.TermsAcceptanceRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TermsServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private TermsAcceptanceRepository termsAcceptanceRepository;
    @Mock
    private UserRepository userRepository;

    private TermsService termsService;

    @BeforeEach
    void setUp() {
        termsService = new TermsService(termsAcceptanceRepository, userRepository, "v1.0");
    }

    @Test
    void returnsConfiguredCurrentVersion() {
        assertThat(termsService.getCurrentVersion()).isEqualTo("v1.0");
    }

    @Test
    void recordsCurrentVersionAndRequestIpWhenNotAlreadyAccepted() {
        User user = new User();
        when(termsAcceptanceRepository.existsByUser_IdAndTermsVersion(USER_ID, "v1.0")).thenReturn(false);
        when(userRepository.getReferenceById(USER_ID)).thenReturn(user);

        termsService.recordAcceptance(USER_ID, "198.51.100.10");

        ArgumentCaptor<TermsAcceptance> acceptance = ArgumentCaptor.forClass(TermsAcceptance.class);
        verify(termsAcceptanceRepository).save(acceptance.capture());
        assertThat(acceptance.getValue().getUser()).isSameAs(user);
        assertThat(acceptance.getValue().getTermsVersion()).isEqualTo("v1.0");
        assertThat(acceptance.getValue().getAcceptedAt()).isBeforeOrEqualTo(Instant.now());
        assertThat(acceptance.getValue().getIpAddress()).isEqualTo("198.51.100.10");
    }

    @Test
    void doesNotSaveDuplicateAcceptanceForCurrentVersion() {
        when(termsAcceptanceRepository.existsByUser_IdAndTermsVersion(USER_ID, "v1.0")).thenReturn(true);

        termsService.recordAcceptance(USER_ID, "198.51.100.10");

        verify(termsAcceptanceRepository, never()).save(any(TermsAcceptance.class));
        verify(userRepository, never()).getReferenceById(USER_ID);
    }

    @Test
    void checksAcceptanceAgainstConfiguredCurrentVersion() {
        when(termsAcceptanceRepository.existsByUser_IdAndTermsVersion(USER_ID, "v1.0")).thenReturn(true);

        assertThat(termsService.hasAcceptedLatest(USER_ID)).isTrue();
    }
}
