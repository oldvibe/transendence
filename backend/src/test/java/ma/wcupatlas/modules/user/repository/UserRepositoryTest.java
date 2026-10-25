package ma.wcupatlas.modules.user.repository;

import static org.assertj.core.api.Assertions.assertThat;

import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User newUser(String email) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash("not-a-real-hash");
        user.setDisplayName("Test User");
        return user;
    }

    @Test
    void findByEmailIgnoreCase_ignoresCase() {
        userRepository.saveAndFlush(newUser("Test.User@Example.com"));

        assertThat(userRepository.findByEmailIgnoreCase("test.user@example.COM")).isPresent();
    }

    @Test
    void findByEmailIgnoreCase_returnsEmptyWhenUnknown() {
        assertThat(userRepository.findByEmailIgnoreCase("nobody@example.com")).isEmpty();
    }

    @Test
    void existsByEmailIgnoreCase_returnsTrueOnlyForExistingEmail() {
        userRepository.saveAndFlush(newUser("exists@example.com"));

        assertThat(userRepository.existsByEmailIgnoreCase("EXISTS@example.com")).isTrue();
        assertThat(userRepository.existsByEmailIgnoreCase("other@example.com")).isFalse();
    }
}
