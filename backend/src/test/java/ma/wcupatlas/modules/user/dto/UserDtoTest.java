package ma.wcupatlas.modules.user.dto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ma.wcupatlas.modules.user.entity.User;
import org.junit.jupiter.api.Test;

class UserDtoTest {

    @Test
    void identifiesPasswordUser() {
        User user = new User();
        user.setPasswordHash("hashed-password");

        UserDto dto = UserDto.from(user);

        assertTrue(dto.hasPassword());
        assertFalse(dto.googleLinked());
    }

    @Test
    void identifiesGoogleOnlyUser() {
        User user = new User();
        user.setGoogleId("google-user-id");

        UserDto dto = UserDto.from(user);

        assertFalse(dto.hasPassword());
        assertTrue(dto.googleLinked());
    }
}
