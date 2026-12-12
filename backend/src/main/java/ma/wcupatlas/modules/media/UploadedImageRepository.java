package ma.wcupatlas.modules.media;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UploadedImageRepository extends JpaRepository<UploadedImage, UUID> {
    void deleteByOwnerTypeAndOwnerId(String ownerType, UUID ownerId);

    long countByOwnerTypeAndOwnerId(String ownerType, UUID ownerId);
}
