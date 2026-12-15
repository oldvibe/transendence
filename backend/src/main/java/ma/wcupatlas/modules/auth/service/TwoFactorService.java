package ma.wcupatlas.modules.auth.service;

import dev.samstevens.totp.code.CodeGenerator;
import dev.samstevens.totp.code.CodeVerifier;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import dev.samstevens.totp.code.DefaultCodeVerifier;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import ma.wcupatlas.modules.auth.dto.TwoFactorEnableResponse;
import ma.wcupatlas.modules.auth.dto.TwoFactorSetupResponse;
import ma.wcupatlas.modules.auth.entity.TwoFactorRecoveryCode;
import ma.wcupatlas.modules.auth.repository.TwoFactorRecoveryCodeRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TwoFactorService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final java.time.Duration LOCK_DURATION = java.time.Duration.ofMinutes(5);
    private static final int RECOVERY_CODE_COUNT = 8;

    private final UserRepository userRepository;
    private final TwoFactorRecoveryCodeRepository recoveryCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final String encryptionKey;
    private final SecretGenerator secretGenerator = new DefaultSecretGenerator();
    private final CodeVerifier codeVerifier;
    private final SecureRandom secureRandom = new SecureRandom();

    public TwoFactorService(
        UserRepository userRepository,
        TwoFactorRecoveryCodeRepository recoveryCodeRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.2fa.encryption-key:}") String encryptionKey
    ) {
        this.userRepository = userRepository;
        this.recoveryCodeRepository = recoveryCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.encryptionKey = encryptionKey;
        CodeGenerator codeGenerator = new DefaultCodeGenerator();
        DefaultCodeVerifier verifier = new DefaultCodeVerifier(codeGenerator, new SystemTimeProvider());
        verifier.setAllowedTimePeriodDiscrepancy(1);
        this.codeVerifier = verifier;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TwoFactorSetupResponse setup(UUID userId) {
        User user = findUserForUpdate(userId);
        if (user.isTwoFactorEnabled()) {
            throw new BusinessException(ErrorCode.TWO_FACTOR_ALREADY_ENABLED,
                LocalizedMessage.of("error.auth.twoFactorAlreadyEnabled"));
        }
        ensureNotLocked(user);
        String secret = secretGenerator.generate();
        user.setTwoFactorSecret(encrypt(secret));
        userRepository.save(user);
        String issuer = "AtlasMatch";
        String label = URLEncoder.encode(issuer + ":" + user.getEmail(), StandardCharsets.UTF_8);
        String issuerParam = URLEncoder.encode(issuer, StandardCharsets.UTF_8);
        String uri = "otpauth://totp/" + label + "?secret=" + secret + "&issuer=" + issuerParam
            + "&algorithm=SHA1&digits=6&period=30";
        return new TwoFactorSetupResponse(secret, uri);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public TwoFactorEnableResponse enable(UUID userId, String code) {
        User user = findUserForUpdate(userId);
        if (user.isTwoFactorEnabled()) {
            throw new BusinessException(ErrorCode.TWO_FACTOR_ALREADY_ENABLED,
                LocalizedMessage.of("error.auth.twoFactorAlreadyEnabled"));
        }
        ensureNotLocked(user);
        String secret = user.getTwoFactorSecret() == null ? null : decrypt(user.getTwoFactorSecret());
        if (secret == null || !codeVerifier.isValidCode(secret, code)) {
            failAttempt(user);
        }
        user.setTwoFactorEnabled(true);
        resetAttempts(user);
        userRepository.save(user);

        List<String> recoveryCodes = new ArrayList<>();
        List<TwoFactorRecoveryCode> hashes = new ArrayList<>();
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            String recoveryCode = generateRecoveryCode();
            recoveryCodes.add(recoveryCode);
            hashes.add(new TwoFactorRecoveryCode(user, hashCode(recoveryCode)));
        }
        recoveryCodeRepository.deleteAllByUser_Id(user.getId());
        recoveryCodeRepository.saveAll(hashes);
        return new TwoFactorEnableResponse(recoveryCodes);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void disable(UUID userId, String currentPassword, String code) {
        User user = findUserForUpdate(userId);
        if (!user.isTwoFactorEnabled()) {
            throw new BusinessException(ErrorCode.TWO_FACTOR_NOT_ENABLED,
                LocalizedMessage.of("error.auth.twoFactorNotEnabled"));
        }
        ensureNotLocked(user);
        String secret = user.getTwoFactorSecret() == null ? null : decrypt(user.getTwoFactorSecret());
        boolean passwordAccepted = user.getPasswordHash() == null
            || (currentPassword != null && passwordEncoder.matches(currentPassword, user.getPasswordHash()));
        if (!passwordAccepted
            || secret == null || !codeVerifier.isValidCode(secret, code)) {
            failAttempt(user);
        }
        user.setTwoFactorEnabled(false);
        user.setTwoFactorSecret(null);
        resetAttempts(user);
        userRepository.save(user);
        recoveryCodeRepository.deleteAllByUser_Id(user.getId());
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public void verifyLoginCode(UUID userId, String code) {
        User user = findUserForUpdate(userId);
        ensureNotLocked(user);
        String secret = user.getTwoFactorSecret() == null ? null : decrypt(user.getTwoFactorSecret());
        boolean valid = secret != null && codeVerifier.isValidCode(secret, code);
        if (!valid) {
            valid = consumeRecoveryCode(user, code);
        }
        if (!valid) {
            failAttempt(user);
        }
        resetAttempts(user);
        userRepository.save(user);
    }

    private boolean consumeRecoveryCode(User user, String code) {
        if (!code.matches("[A-Fa-f0-9-]{20,32}")) {
            return false;
        }
        String hash = hashCode(code);
        for (TwoFactorRecoveryCode recoveryCode : recoveryCodeRepository.findAllByUser_Id(user.getId())) {
            if (MessageDigest.isEqual(
                recoveryCode.getCodeHash().getBytes(StandardCharsets.US_ASCII),
                hash.getBytes(StandardCharsets.US_ASCII))) {
                recoveryCodeRepository.delete(recoveryCode);
                return true;
            }
        }
        return false;
    }

    private void ensureNotLocked(User user) {
        if (user.getTwoFactorLockedUntil() != null
            && user.getTwoFactorLockedUntil().isAfter(java.time.Instant.now())) {
            throw new BusinessException(ErrorCode.TWO_FACTOR_LOCKED,
                LocalizedMessage.of("error.auth.twoFactorLocked"));
        }

        if (user.getTwoFactorLockedUntil() != null) {
            resetAttempts(user);
        }
    }

    private User findUserForUpdate(UUID userId) {
        return userRepository.findByIdForUpdate(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private void failAttempt(User user) {
        int failures = user.getTwoFactorFailedAttempts() + 1;
        if (failures >= MAX_FAILED_ATTEMPTS) {
            user.setTwoFactorFailedAttempts(0);
            user.setTwoFactorLockedUntil(java.time.Instant.now().plus(LOCK_DURATION));
        } else {
            user.setTwoFactorFailedAttempts(failures);
        }
        userRepository.save(user);
        throw new BusinessException(ErrorCode.INVALID_TWO_FACTOR_CODE,
            LocalizedMessage.of("error.auth.twoFactorInvalidCode"));
    }

    private void resetAttempts(User user) {
        user.setTwoFactorFailedAttempts(0);
        user.setTwoFactorLockedUntil(null);
    }

    private String generateRecoveryCode() {
        byte[] bytes = new byte[12];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().withUpperCase().formatHex(bytes);
    }

    private String hashCode(String code) {
        try {
            String normalized = code.replace("-", "").trim().toUpperCase(java.util.Locale.ROOT);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(normalized.getBytes(StandardCharsets.US_ASCII)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private String encrypt(String value) {
        try {
            byte[] nonce = new byte[12];
            secureRandom.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, encryptionSecret(), new GCMParameterSpec(128, nonce));
            byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
            byte[] encrypted = new byte[nonce.length + ciphertext.length];
            System.arraycopy(nonce, 0, encrypted, 0, nonce.length);
            System.arraycopy(ciphertext, 0, encrypted, nonce.length, ciphertext.length);
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to encrypt the 2FA secret", exception);
        }
    }

    private String decrypt(String value) {
        try {
            byte[] encrypted = Base64.getDecoder().decode(value);
            byte[] nonce = java.util.Arrays.copyOfRange(encrypted, 0, 12);
            byte[] ciphertext = java.util.Arrays.copyOfRange(encrypted, 12, encrypted.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, encryptionSecret(), new GCMParameterSpec(128, nonce));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            throw new IllegalStateException("Unable to decrypt the stored 2FA secret", exception);
        }
    }

    private SecretKeySpec encryptionSecret() {
        try {
            byte[] decoded = Base64.getDecoder().decode(encryptionKey);
            if (decoded.length != 32) {
                throw new IllegalStateException("APP_2FA_ENCRYPTION_KEY must be a base64-encoded 32-byte key");
            }
            return new SecretKeySpec(decoded, "AES");
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("APP_2FA_ENCRYPTION_KEY must be a base64-encoded 32-byte key", exception);
        }
    }
}
