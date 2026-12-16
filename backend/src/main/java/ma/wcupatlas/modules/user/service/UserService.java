package ma.wcupatlas.modules.user.service;

import java.util.UUID;
import java.util.Locale;
import ma.wcupatlas.modules.auth.security.PasswordRules;
import ma.wcupatlas.modules.auth.security.SignInsEndedEvent;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.dto.ChangeEmailRequest;
import ma.wcupatlas.modules.user.dto.ChangePasswordRequest;
import ma.wcupatlas.modules.user.dto.DeleteUser;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.dto.UserUpdateRequest;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.UnauthorizedException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ApplicationEventPublisher events;
    private PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.events = events;
    }

    @Autowired
    public void setPasswordEncoder(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public UserDto getCurrentUser(UUID userId) {
        return UserDto.from(findById(userId));
    }

    @Transactional
    public UserDto updateCurrentUser(UUID userId, UserUpdateRequest request) {
        User user = findById(userId);

        if (request.displayName() != null && !request.displayName().isBlank()) {
            user.setDisplayName(request.displayName().trim());
        }

        return UserDto.from(userRepository.save(user));
    }

    @Transactional
    public UserDto changeEmail(UUID userId, ChangeEmailRequest request) {
        User user = findById(userId);
        verifyCurrentPassword(user, request.currentPassword());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException(ErrorCode.EMAIL_ALREADY_EXISTS,
                LocalizedMessage.of("error.conflict.emailRegistered", email));
        }
        user.setEmail(email);
        return UserDto.from(userRepository.save(user));
    }

    /** Returns the updated identity: sessions that still hold the old password hash are signed out. */
    @Transactional
    public UserPrincipal changePassword(UUID userId, ChangePasswordRequest request) {
        User user = findById(userId);
        verifyCurrentPassword(user, request.currentPassword());
        PasswordRules.requireHashable(request.newPassword());
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        events.publishEvent(new SignInsEndedEvent(userId));
        return UserPrincipal.from(userRepository.save(user));
    }

    @Transactional
    public void deleteCurrentUser(UUID userId, DeleteUser request) {
        User user = findById(userId);
        verifyCurrentPassword(user, request.password());
        if (user.getRoles().stream().anyMatch(role -> "ADMIN".equals(role.getName()))) {
            throw new ConflictException(ErrorCode.ADMIN_SELF_LOCKOUT,
                LocalizedMessage.of("error.admin.selfLockout"));
        }
        userRepository.delete(user);
        events.publishEvent(new SignInsEndedEvent(userId));
    }

    private void verifyCurrentPassword(User user, String currentPassword) {
        if (user.getPasswordHash() == null) return; // OAuth user - no password to check
        if (user.getPasswordHash() == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new UnauthorizedException(ErrorCode.WRONG_PASSWORD,
                "Incorrect password. Try again or reset it.");
        }
    }

    private User findById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
