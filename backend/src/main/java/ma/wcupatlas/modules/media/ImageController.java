package ma.wcupatlas.modules.media;

import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/media/uploads")
public class ImageController {
    private final ImageUploadService service;
    public ImageController(ImageUploadService service) { this.service = service; }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> image(@PathVariable UUID id) {
        UploadedImage image = service.get(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(image.getContentType()))
            .header("X-Content-Type-Options", "nosniff")
            .cacheControl(CacheControl.noCache()).body(image.getContent());
    }
}
