package ma.wcupatlas.modules.friend.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Repository behaviour for the friend model against real Postgres 17:
 * direction-independent lookups and status-scoped listings. Flyway stays off in
 * slices, so the schema comes from the JPA mappings; {@code FreshMigrationTest}
 * covers the real migration.
 */
@DataJpaTest(showSql = false, properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class FriendRepositoryTest {

    @Autowired
    private FriendRepository friends;

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanTables() {
        jdbc.update("DELETE FROM friends");
        jdbc.update("DELETE FROM users");
    }

    @Test
    void persistsPendingRequestAndLoadsBothUsers() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));

        Friend friend = friend(alice, bob, FriendStatus.PENDING);
        UUID id = friends.saveAndFlush(friend).getId();

        entityManager.clear();

        Friend reloaded = friends.findById(id).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(FriendStatus.PENDING);
        assertThat(reloaded.getRequester().getId()).isEqualTo(alice.getId());
        assertThat(reloaded.getAddressee().getId()).isEqualTo(bob.getId());
    }

    @Test
    void findsFriendshipInEitherDirection() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        friends.saveAndFlush(friend(alice, bob, FriendStatus.PENDING));

        assertThat(friends.findBetweenUsers(alice.getId(), bob.getId())).isPresent();
        assertThat(friends.findBetweenUsers(bob.getId(), alice.getId())).isPresent();
        assertThat(friends.existsBetweenUsers(alice.getId(), bob.getId())).isTrue();
        assertThat(friends.existsBetweenUsers(bob.getId(), alice.getId())).isTrue();
        assertThat(friends.existsBetweenUsers(alice.getId(), carol.getId())).isFalse();
    }

    @Test
    void listsAcceptedFriendshipsForEitherParticipant() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        friends.saveAndFlush(friend(alice, bob, FriendStatus.ACCEPTED));
        friends.saveAndFlush(friend(carol, alice, FriendStatus.ACCEPTED));
        friends.saveAndFlush(friend(bob, carol, FriendStatus.PENDING));

        assertThat(friends.findAllForUser(alice.getId(), FriendStatus.ACCEPTED))
            .extracting(f -> f.getRequester().getId(), f -> f.getAddressee().getId())
            .containsExactlyInAnyOrder(
                tuple(alice.getId(), bob.getId()),
                tuple(carol.getId(), alice.getId())
            );
        assertThat(friends.findAllForUser(bob.getId(), FriendStatus.ACCEPTED)).hasSize(1);
        assertThat(friends.findAllForUser(carol.getId(), FriendStatus.PENDING)).hasSize(1);
    }

    @Test
    void listsRequestsByRecipientAndSender() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        friends.saveAndFlush(friend(alice, bob, FriendStatus.PENDING));
        friends.saveAndFlush(friend(alice, carol, FriendStatus.PENDING));
        friends.saveAndFlush(friend(bob, alice, FriendStatus.ACCEPTED));

        assertThat(friends.findByAddresseeIdAndStatus(bob.getId(), FriendStatus.PENDING))
            .extracting(f -> f.getRequester().getId())
            .containsExactly(alice.getId());
        assertThat(friends.findByRequesterIdAndStatus(alice.getId(), FriendStatus.PENDING))
            .extracting(f -> f.getAddressee().getId())
            .containsExactlyInAnyOrder(bob.getId(), carol.getId());
    }

    private static User user(String email, String displayName) {
        User user = new User();
        user.setEmail(email);
        user.setDisplayName(displayName);
        return user;
    }

    private static Friend friend(User requester, User addressee, FriendStatus status) {
        Friend friend = new Friend();
        friend.setRequester(requester);
        friend.setAddressee(addressee);
        friend.setStatus(status);
        return friend;
    }
}
