package ma.wcupatlas.modules.media;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ImageUploadService {
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELS = 16_000_000L;
    private final UploadedImageRepository images;

    public ImageUploadService(UploadedImageRepository images) { this.images = images; }

    @Transactional
    public String store(MultipartFile file, String ownerType, UUID ownerId) {
        if (file == null || file.isEmpty()) throw new BusinessException(ErrorCode.IMAGE_REQUIRED, "Choose an image to upload.");
        if (file.getSize() > MAX_BYTES) throw new BusinessException(ErrorCode.IMAGE_TOO_LARGE, "The image is too large. Please choose one smaller than 5 MB.");
        try {
            byte[] data = file.getBytes();
            try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(data))) {
                if (input == null) throw new BusinessException(ErrorCode.INVALID_IMAGE, "This isn't a valid image. Please choose another file.");
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                if (!readers.hasNext()) throw new BusinessException(ErrorCode.UNSUPPORTED_IMAGE_FORMAT, "Choose a JPEG or PNG image.");
                ImageReader reader = readers.next();
                try {
                    reader.setInput(input, true, true);
                    String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    String contentType = switch (format) {
                        case "jpeg", "jpg" -> "image/jpeg";
                        case "png" -> "image/png";
                        default -> throw new BusinessException(ErrorCode.UNSUPPORTED_IMAGE_FORMAT, "Choose a JPEG or PNG image.");
                    };
                    int width = reader.getWidth(0), height = reader.getHeight(0);
                    if (width <= 0 || height <= 0 || width > 4096 || height > 4096 || (long) width * height > MAX_PIXELS)
                        throw new BusinessException(ErrorCode.IMAGE_DIMENSIONS_TOO_LARGE, "The image dimensions are too large. Please choose a smaller image.");
                    if (reader.read(0) == null) throw new BusinessException(ErrorCode.INVALID_IMAGE, "This isn't a valid image. Please choose another file.");
                    UUID id = UUID.randomUUID();
                    images.deleteByOwnerTypeAndOwnerId(ownerType, ownerId);
                    images.flush();
                    images.save(new UploadedImage(id, contentType, data, ownerType, ownerId));
                    return "/api/v1/media/uploads/" + id;
                } finally { reader.dispose(); }
            }
        } catch (IOException | IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE, "This isn't a valid image. Please choose another file.");
        }
    }

    @Transactional
    public void delete(String ownerType, UUID ownerId) {
        images.deleteByOwnerTypeAndOwnerId(ownerType, ownerId);
    }

    @Transactional(readOnly = true)
    public UploadedImage get(UUID id) {
        return images.findById(id).orElseThrow(() -> new ResourceNotFoundException("Image", id));
    }
}
