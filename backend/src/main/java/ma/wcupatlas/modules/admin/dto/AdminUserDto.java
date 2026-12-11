package ma.wcupatlas.modules.admin.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.user.entity.User;

public record AdminUserDto(
    UUID id,
    String email,
    String displayName,
    String image,
    boolean anonymous,
    boolean enabled,
    boolean twoFactorEnabled,
    boolean hasPassword,
    boolean googleLinked,
    List<String> roles,
    OffsetDateTime createdAt
) {
    public static AdminUserDto from(User user) {
        return new AdminUserDto(
            user.getId(),
            user.getEmail(),
            user.getDisplayName(),
            user.getImage(),
            user.isAnonymous(),
            user.isEnabled(),
            user.isTwoFactorEnabled(),
            user.getPasswordHash() != null,
            user.getGoogleId() != null,
            user.getRoles().stream().map(role -> role.getName()).sorted().toList(),
            user.getCreatedAt()
        );
    }
}
