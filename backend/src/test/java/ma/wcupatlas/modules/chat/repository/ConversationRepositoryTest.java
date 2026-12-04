package ma.wcupatlas.modules.chat.repository;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.EntityManager;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationParticipant;
import ma.wcupatlas.modules.chat.entity.ConversationType;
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
 * Repository behaviour for the conversation model against real Postgres 17:
 * the bidirectional participant association, participant-scoped lookups and
 * cascade removal. Flyway stays off in slices, so the schema comes from the
 * JPA mappings; {@code FreshMigrationTest} covers the real migration.
 */
@DataJpaTest(showSql = false, properties = "spring.jpa.hibernate.ddl-auto=create-drop")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class ConversationRepositoryTest {

    @Autowired
    private ConversationRepository conversations;

    @Autowired
    private ConversationParticipantRepository participants;

    @Autowired
    private UserRepository users;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanTables() {
        // chat_messages references both conversations and users, so it has to
        // go before either parent row is deleted.
        jdbc.update("DELETE FROM chat_messages");
        jdbc.update("DELETE FROM conversation_participants");
        jdbc.update("DELETE FROM conversations");
        jdbc.update("DELETE FROM users");
    }

    @Test
    void persistsParticipantsAndLoadsBothSidesOfTheAssociation() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));

        Conversation conversation = conversation(alice, "Fans in Casablanca");
        participant(conversation, alice);
        participant(conversation, bob);
        UUID id = conversations.saveAndFlush(conversation).getId();

        entityManager.clear();

        Conversation reloaded = conversations.findById(id).orElseThrow();
        assertThat(reloaded.getType()).isEqualTo(ConversationType.GROUP);
        assertThat(reloaded.getTitle()).isEqualTo("Fans in Casablanca");
        assertThat(reloaded.getCreatedBy().getId()).isEqualTo(alice.getId());
        assertThat(reloaded.getParticipants()).hasSize(2);
        assertThat(reloaded.getParticipants())
            .extracting(p -> p.getUser().getId())
            .containsExactlyInAnyOrder(alice.getId(), bob.getId());
        assertThat(reloaded.getParticipants())
            .allSatisfy(p -> assertThat(p.getConversation().getId()).isEqualTo(id));

        assertThat(participants.existsByConversationIdAndUserId(id, alice.getId())).isTrue();
        assertThat(participants.existsByConversationIdAndUserId(id, bob.getId())).isTrue();
        assertThat(participants.countByConversationId(id)).isEqualTo(2);
    }

    @Test
    void findsOnlyConversationsTheUserParticipatesIn() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));
        User bob = users.saveAndFlush(user("bob@example.com", "Bob"));
        User carol = users.saveAndFlush(user("carol@example.com", "Carol"));

        Conversation aliceAndBob = conversation(alice, "Alice and Bob");
        participant(aliceAndBob, alice);
        participant(aliceAndBob, bob);

        Conversation bobAndCarol = conversation(bob, "Bob and Carol");
        participant(bobAndCarol, bob);
        participant(bobAndCarol, carol);

        conversations.saveAndFlush(aliceAndBob);
        conversations.saveAndFlush(bobAndCarol);

        assertThat(conversations.findByParticipantUserId(bob.getId()))
            .extracting(Conversation::getId)
            .containsExactlyInAnyOrder(aliceAndBob.getId(), bobAndCarol.getId());
        assertThat(conversations.findByParticipantUserId(alice.getId()))
            .extracting(Conversation::getId)
            .containsExactly(aliceAndBob.getId());
        assertThat(conversations.findByParticipantUserId(carol.getId()))
            .extracting(Conversation::getId)
            .containsExactly(bobAndCarol.getId());
    }

    @Test
    void deletingConversationRemovesItsParticipants() {
        User alice = users.saveAndFlush(user("alice@example.com", "Alice"));

        Conversation conversation = conversation(alice, "Temporary");
        participant(conversation, alice);
        UUID id = conversations.saveAndFlush(conversation).getId();

        conversations.delete(conversations.findById(id).orElseThrow());
        conversations.flush();

        assertThat(participants.countByConversationId(id)).isZero();
        assertThat(conversations.findById(id)).isEmpty();
    }

    private static User user(String email, String displayName) {
        User user = new User();
        user.setEmail(email);
        user.setDisplayName(displayName);
        return user;
    }

    private static Conversation conversation(User creator, String title) {
        Conversation conversation = new Conversation();
        conversation.setType(ConversationType.GROUP);
        conversation.setTitle(title);
        conversation.setCreatedBy(creator);
        return conversation;
    }

    private static ConversationParticipant participant(Conversation conversation, User user) {
        ConversationParticipant participant = new ConversationParticipant();
        participant.setUser(user);
        conversation.addParticipant(participant);
        return participant;
    }
}
