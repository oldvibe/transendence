package ma.wcupatlas.modules.media;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.UUID;
import ma.wcupatlas.modules.user.dto.UserDto;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageAssignmentService {
    private final ImageUploadService images;
    private final UserRepository users;
    private final EntityManager entityManager;

    public ImageAssignmentService(ImageUploadService images, UserRepository users, EntityManager entityManager) {
        this.images = images;
        this.users = users;
        this.entityManager = entityManager;
    }

    @Transactional
    public UserDto setAvatar(UUID userId, MultipartFile file) {
        var user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        user.setImage(images.store(file, "avatar", userId));
        return UserDto.from(user);
    }

    @Transactional
    public UserDto removeAvatar(UUID userId) {
        var user = users.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User", userId));
        entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE);
        user.setImage(null);
        images.delete("avatar", userId);
        return UserDto.from(user);
    }
}
