package ma.wcupatlas.modules.user.dto;

import java.util.UUID;
import ma.wcupatlas.modules.user.entity.User;

public record UserDto(UUID id, String email, String displayName, String image, boolean anonymous) {
    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getEmail(), user.getDisplayName(), user.getImage(), user.isAnonymous());
    }
}
