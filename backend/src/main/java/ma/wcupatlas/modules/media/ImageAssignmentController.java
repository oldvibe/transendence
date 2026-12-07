package ma.wcupatlas.modules.media;

import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.dto.UserDto;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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
}
