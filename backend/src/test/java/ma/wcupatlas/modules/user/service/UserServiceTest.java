package ma.wcupatlas.modules.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.user.dto.UserUpdateRequest;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import ma.wcupatlas.modules.user.dto.DeleteUser;
import ma.wcupatlas.modules.user.dto.ChangeEmailRequest;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.UnauthorizedException;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;
    private User user;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
        userService.setPasswordEncoder(passwordEncoder);
        user = new User();
        ReflectionTestUtils.setField(user, "id", USER_ID);
        user.setEmail("alice@example.com");
        user.setDisplayName("Alice");
        user.setPasswordHash("hashed-password");
    }

    @Test
    void getCurrentUserReturnsDto() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        var result = userService.getCurrentUser(USER_ID);

        assertThat(result.id()).isEqualTo(USER_ID);
        assertThat(result.email()).isEqualTo("alice@example.com");
    }

    @Test
    void getCurrentUserReturnsNotFoundForUnknownId() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUser(USER_ID))
            .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteCurrentUserDeletesExistingUser() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashed-password")).thenReturn(true);

        userService.deleteCurrentUser(USER_ID, new DeleteUser("password"));

        verify(userRepository).delete(user);
    }

    @Test
    void deleteCurrentUserWithGoogleAccountSkipsPasswordCheck() {
        user.setPasswordHash(null);
        user.setGoogleId("google-123");
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        userService.deleteCurrentUser(USER_ID, new DeleteUser(null));

        verify(userRepository).delete(user);
        verify(passwordEncoder, never()).matches(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void deleteCurrentUserReturnsNotFoundForUnknownId() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteCurrentUser(USER_ID, new DeleteUser("password")))
            .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).delete(user);
    }

    @Test
    void updateCurrentUserReturnsNotFoundForUnknownId() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateCurrentUser(USER_ID, new UserUpdateRequest(null, null)))
            .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).save(user);
    }

    @Test
    void updateCurrentUserAppliesChanges() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        var result = userService.updateCurrentUser(
            USER_ID, new UserUpdateRequest("Alice Updated", " image.png "));

        assertThat(result.displayName()).isEqualTo("Alice Updated");
        assertThat(result.email()).isEqualTo("alice@example.com");
        assertThat(result.image()).isEqualTo("image.png");
    }

    @Test
    void updateCurrentUserDoesNotChangeEmail() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        var result = userService.updateCurrentUser(
            USER_ID, new UserUpdateRequest("Alice Updated", null));

        assertThat(result.email()).isEqualTo("alice@example.com");
        verify(userRepository, never()).existsByEmailIgnoreCase(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void updateCurrentUserLeavesOmittedFieldsUnchanged() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        var result = userService.updateCurrentUser(USER_ID, new UserUpdateRequest(null, null));

        assertThat(result.displayName()).isEqualTo("Alice");
        assertThat(result.email()).isEqualTo("alice@example.com");
        verify(userRepository, never()).existsByEmailIgnoreCase(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void changeEmailUpdatesEmailAndNormalizes() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashed-password")).thenReturn(true);
        when(userRepository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);

        var result = userService.changeEmail(USER_ID, new ChangeEmailRequest(" NEW@example.com ", "password"));

        assertThat(result.email()).isEqualTo("new@example.com");
        verify(userRepository).save(user);
    }

    @Test
    void changeEmailRejectsWrongPassword() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed-password")).thenReturn(false);

        assertThatThrownBy(() -> userService.changeEmail(USER_ID, new ChangeEmailRequest("new@example.com", "wrong")))
            .isInstanceOf(UnauthorizedException.class);
        verify(userRepository, never()).save(user);
    }

    @Test
    void changeEmailRejectsEmailAlreadyTaken() {
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashed-password")).thenReturn(true);
        when(userRepository.existsByEmailIgnoreCase("taken@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.changeEmail(USER_ID, new ChangeEmailRequest("taken@example.com", "password")))
            .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(user);
    }}
