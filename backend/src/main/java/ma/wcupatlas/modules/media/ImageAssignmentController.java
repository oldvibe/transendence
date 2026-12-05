package ma.wcupatlas.modules.media;

import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.dto.UserDto;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
public class ImageAssignmentController {
    private final ImageAssignmentService service;
    public ImageAssignmentController(ImageAssignmentService service) { this.service = service; }

    @PostMapping(value = "/api/v1/users/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UserDto uploadAvatar(@AuthenticationPrincipal UserPrincipal principal, @RequestPart("file") MultipartFile file) {
        return service.setAvatar(principal.userId(), file);
    }

    @DeleteMapping("/api/v1/users/me/avatar")
    public UserDto removeAvatar(@AuthenticationPrincipal UserPrincipal principal) {
        return service.removeAvatar(principal.userId());
    }

    @PostMapping(value = "/api/v1/admin/media/{type}/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImageResult uploadCatalogImage(@PathVariable String type, @PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return new ImageResult(service.setCatalogImage(type, id, file));
    }

    @DeleteMapping("/api/v1/admin/media/{type}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCatalogImage(@PathVariable String type, @PathVariable UUID id) {
        service.removeCatalogImage(type, id);
    }

    public record ImageResult(String imageUrl) {}
}
