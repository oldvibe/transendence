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

        assertThat(friends.findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            alice.getId(), bob.getId(), bob.getId(), alice.getId())).isPresent();
        assertThat(friends.findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            bob.getId(), alice.getId(), alice.getId(), bob.getId())).isPresent();
        assertThat(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            alice.getId(), bob.getId(), bob.getId(), alice.getId())).isTrue();
        assertThat(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            bob.getId(), alice.getId(), alice.getId(), bob.getId())).isTrue();
        assertThat(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            alice.getId(), carol.getId(), carol.getId(), alice.getId())).isFalse();
    }

    @Test
    void listsAcceptedFriendshipsForEitherParticipant() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        friends.saveAndFlush(friend(alice, bob, FriendStatus.ACCEPTED));
        friends.saveAndFlush(friend(carol, alice, FriendStatus.ACCEPTED));
        friends.saveAndFlush(friend(bob, carol, FriendStatus.PENDING));

        assertThat(friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED, alice.getId(), FriendStatus.ACCEPTED, alice.getId()))
            .extracting(f -> f.getRequester().getId(), f -> f.getAddressee().getId())
            .containsExactlyInAnyOrder(
                tuple(alice.getId(), bob.getId()),
                tuple(carol.getId(), alice.getId())
            );
        assertThat(friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED, bob.getId(), FriendStatus.ACCEPTED, bob.getId())).hasSize(1);
        assertThat(friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.PENDING, carol.getId(), FriendStatus.PENDING, carol.getId())).hasSize(1);
    }

    @Test
    void listsRequestsByRecipientAndSender() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        friends.saveAndFlush(friend(alice, bob, FriendStatus.PENDING));
        friends.saveAndFlush(friend(alice, carol, FriendStatus.PENDING));
        friends.saveAndFlush(friend(bob, alice, FriendStatus.ACCEPTED));

        assertThat(friends.findByAddresseeIdAndStatusOrderByCreatedAtDesc(
            bob.getId(), FriendStatus.PENDING))
            .extracting(f -> f.getRequester().getId())
            .containsExactly(alice.getId());
        assertThat(friends.findByRequesterIdAndStatusOrderByCreatedAtDesc(
            alice.getId(), FriendStatus.PENDING))
            .extracting(f -> f.getAddressee().getId())
            .containsExactlyInAnyOrder(bob.getId(), carol.getId());
    }

    @Test
    void findsARequestOnlyForItsAddressee() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        UUID requestId = friends
            .saveAndFlush(friend(alice, bob, FriendStatus.PENDING))
            .getId();

        assertThat(friends.findByIdAndAddresseeId(requestId, bob.getId())).isPresent();
        assertThat(friends.findByIdAndAddresseeId(requestId, carol.getId())).isEmpty();
        assertThat(friends.findByIdAndAddresseeId(requestId, alice.getId())).isEmpty();
    }

    @Test
    void persistsRejectedRequests() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));

        UUID id = friends
            .saveAndFlush(friend(alice, bob, FriendStatus.REJECTED))
            .getId();

        entityManager.clear();

        assertThat(friends.findById(id).orElseThrow().getStatus())
            .isEqualTo(FriendStatus.REJECTED);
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
