package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;
import ma.wcupatlas.modules.auth.repository.TwoFactorRecoveryCodeRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class TwoFactorServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private TwoFactorRecoveryCodeRepository recoveryCodeRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private TwoFactorService twoFactorService;

    @BeforeEach
    void setUp() {
        twoFactorService = new TwoFactorService(
            userRepository, recoveryCodeRepository, passwordEncoder, "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
    }

    @Test
    void failedEnableChecksPersistAttemptsAndLockAfterFiveFailures() {
        User user = new User();
        UUID userId = UUID.randomUUID();
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", userId);
        when(userRepository.findByIdForUpdate(userId)).thenReturn(java.util.Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThatThrownBy(() -> twoFactorService.enable(userId, "000000"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(ErrorCode.INVALID_TWO_FACTOR_CODE);
        }

        assertThat(user.getTwoFactorFailedAttempts()).isZero();
        assertThat(user.getTwoFactorLockedUntil()).isNotNull();
        verify(userRepository, org.mockito.Mockito.times(5)).save(user);
        assertThatThrownBy(() -> twoFactorService.enable(userId, "000000"))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(ErrorCode.TWO_FACTOR_LOCKED);
    }

    @Test
    void setupReturnsOtpUriAndPersistsOnlyEncryptedSecret() {
        User user = new User();
        UUID userId = UUID.randomUUID();
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", userId);
        user.setEmail("alice@example.com");
        when(userRepository.findByIdForUpdate(userId)).thenReturn(java.util.Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = twoFactorService.setup(userId);

        assertThat(response.secret()).isNotBlank();
        assertThat(response.otpauthUri()).contains("otpauth://totp/", "algorithm=SHA1", "digits=6", "period=30");
        assertThat(user.getTwoFactorSecret()).isNotEqualTo(response.secret());
        assertThat(new String(java.util.Base64.getDecoder().decode(user.getTwoFactorSecret())))
            .doesNotContain(response.secret());
    }
}
