package ma.wcupatlas.modules.user.service;

import java.util.UUID;
import java.util.Locale;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.dto.UserUpdateRequest;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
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

        if (request.email() != null && !request.email().isBlank()) {
            String email = request.email().trim().toLowerCase(Locale.ROOT);
            if (!email.equalsIgnoreCase(user.getEmail()) && userRepository.existsByEmailIgnoreCase(email)) {
                throw new ConflictException(LocalizedMessage.of("error.conflict.emailRegistered", email));
            }
            user.setEmail(email);
        }

        if (request.image() != null) {
            user.setImage(request.image().trim());
        }

        return UserDto.from(userRepository.save(user));
    }

    @Transactional
    public void deleteCurrentUser(UUID userId) {
        userRepository.delete(findById(userId));
    }

    private User findById(UUID userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
