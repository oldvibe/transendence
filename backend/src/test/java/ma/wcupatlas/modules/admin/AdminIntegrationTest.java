package ma.wcupatlas.modules.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.TestData;
import ma.wcupatlas.modules.admin.service.AdminService;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.community.entity.CommunityChannel;
import ma.wcupatlas.modules.community.repository.CommunityChannelRepository;
import ma.wcupatlas.modules.media.UploadedImage;
import ma.wcupatlas.modules.media.UploadedImageRepository;
import ma.wcupatlas.modules.trips.entity.Trip;
import ma.wcupatlas.modules.trips.repository.TripRepository;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.mock.web.MockHttpSession;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresProperties.class)
class AdminIntegrationTest {

    private static final String PASSWORD = "StrongPass123!";
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired private WebApplicationContext context;
    @Autowired private RoleRepository roles;
    @Autowired private UserRepository users;
    @Autowired private AdminService adminService;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private CityRepository cities;
    @Autowired private TripRepository trips;
    @Autowired private CommunityChannelRepository channels;
    @Autowired private UploadedImageRepository images;

    private final List<UUID> createdUserIds = new ArrayList<>();
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
        role("USER");
        role("ADMIN");
    }

    @AfterEach
    void cleanUpUsers() {
        createdUserIds.forEach(id -> users.findById(id).ifPresent(users::delete));
        users.flush();
        createdUserIds.clear();
    }

    @Test
    void adminRoutesReturnJson401403AndAllowAdmins() throws Exception {
        User regular = createUser(false);
        User administrator = createUser(true);

        mvc.perform(get("/api/v1/admin/users"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
        mvc.perform(get("/api/v1/admin/users").with(user(UserPrincipal.from(regular))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(get("/api/v1/admin/users").with(user(UserPrincipal.from(administrator))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void adminWriteRequiresCsrfAndDisabledUsersLoseExistingAccess() throws Exception {
        User administrator = createUser(true);
        User target = createUser(false);
        MvcResult login = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/v1/auth/login")
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of(
                    "email", administrator.getEmail(), "password", PASSWORD))))
            .andExpect(status().isOk())
            .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);

        mvc.perform(get("/api/v1/admin/users").session(session))
            .andExpect(status().isOk());
        mvc.perform(patch("/api/v1/admin/users/{id}/status", target.getId())
                .session(session)
                .contentType(APPLICATION_JSON)
                .content("{\"enabled\":false}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mvc.perform(patch("/api/v1/admin/users/{id}/status", target.getId())
                .session(session)
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"enabled\":false}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(get("/api/v1/users/me").with(user(UserPrincipal.from(target))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
    }

    @Test
    void roleChangesAreAppliedToExistingSessionAuthoritiesAndSelfDemotionIsBlocked() throws Exception {
        User administrator = createUser(true);
        User target = createUser(false);

        mvc.perform(patch("/api/v1/admin/users/{id}/roles", target.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"roles\":[\"ADMIN\"]}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.roles[0]").value("ADMIN"));

        mvc.perform(get("/api/v1/admin/users").with(user(UserPrincipal.from(target))))
            .andExpect(status().isOk());

        mvc.perform(patch("/api/v1/admin/users/{id}/roles", target.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"roles\":[\"USER\"]}"))
            .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/users").with(user(UserPrincipal.from(target))))
            .andExpect(status().isForbidden());

        mvc.perform(patch("/api/v1/admin/users/{id}/roles", administrator.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"roles\":[\"USER\"]}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("ADMIN_SELF_LOCKOUT"));
    }

    @Test
    void invalidSearchAndRoleInputsAreRejected() throws Exception {
        User administrator = createUser(true);
        mvc.perform(get("/api/v1/admin/users").with(user(UserPrincipal.from(administrator)))
                .param("q", "x".repeat(101)))
            .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/admin/users/{id}/roles", UUID.randomUUID())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"roles\":[\"SUPERUSER\"]}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void lastEnabledAdminCannotBeDisabledDemotedOrDeleted() throws Exception {
        User administrator = createUser(true);
        UUID actorId = UUID.randomUUID();

        assertLastAdminRequired(() -> adminService.setEnabled(actorId, administrator.getId(), false));
        assertLastAdminRequired(() -> adminService.setRoles(actorId, administrator.getId(), List.of("USER")));
        assertLastAdminRequired(() -> adminService.deleteUser(actorId, administrator.getId()));
    }

    @Test
    void registrationAndProfileUpdateCannotMassAssignAdminRole() throws Exception {
        String email = "mass-assignment-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/v1/auth/register")
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of(
                    "email", email,
                    "password", PASSWORD,
                    "displayName", "Regular User",
                    "termsAccepted", true,
                    "roles", List.of("ADMIN")))))
            .andExpect(status().isCreated());

        User registered = users.findByEmailIgnoreCase(email).orElseThrow();
        createdUserIds.add(registered.getId());
        assertThat(registered.getRoles()).extracting(Role::getName).containsExactly("USER");

        mvc.perform(patch("/api/v1/users/me")
                .with(user(UserPrincipal.from(registered)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"displayName\":\"Updated\",\"roles\":[\"ADMIN\"]}"))
            .andExpect(status().isOk());

        User updated = users.findById(registered.getId()).orElseThrow();
        assertThat(updated.getRoles()).extracting(Role::getName).containsExactly("USER");
    }

    @Test
    void adminCanHideAndRestoreTripsAndDeletedCreatorsAreDetachedFromChannels() throws Exception {
        User administrator = createUser(true);
        User author = createUser(false);
        var city = cities.saveAndFlush(TestData.city("Admin City", "admin-" + UUID.randomUUID()));
        Trip trip = new Trip();
        trip.setOwner(author);
        trip.setCity(city);
        trip.setTitle("Moderated trip");
        trip.setStartDate(LocalDate.of(2030, 6, 1));
        trip.setEndDate(LocalDate.of(2030, 6, 2));
        trips.saveAndFlush(trip);

        CommunityChannel channel = new CommunityChannel();
        channel.setName("Owned channel");
        channel.setCreatedBy(author);
        channel = channels.saveAndFlush(channel);

        mvc.perform(get("/api/v1/trips").with(user(UserPrincipal.from(author))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(patch("/api/v1/admin/moderation/TRIP/{id}", trip.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"hidden\":true}"))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/trips").with(user(UserPrincipal.from(author))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/v1/admin/moderation").with(user(UserPrincipal.from(administrator)))
                .param("type", "TRIP")
                .param("hidden", "true"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].title").value("Moderated trip"));
        mvc.perform(patch("/api/v1/admin/moderation/TRIP/{id}", trip.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content("{\"hidden\":false}"))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/trips").with(user(UserPrincipal.from(author))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content.length()").value(1));

        images.saveAndFlush(new UploadedImage(
            UUID.randomUUID(), "image/png", new byte[] { 1 }, "avatar", author.getId()));
        mvc.perform(delete("/api/v1/admin/users/{id}", author.getId())
                .with(user(UserPrincipal.from(administrator)))
                .with(csrf()))
            .andExpect(status().isNoContent());
        assertThat(users.findById(author.getId())).isEmpty();
        assertThat(channels.findById(channel.getId()).orElseThrow().getCreatedBy()).isNull();
        assertThat(images.countByOwnerTypeAndOwnerId("avatar", author.getId())).isZero();
    }

    @Test
    void loginSessionContainsAdminAuthority() throws Exception {
        User administrator = createUser(true);
        MvcResult login = mvc.perform(post("/api/v1/auth/login")
                .with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of(
                    "email", administrator.getEmail(), "password", PASSWORD))))
            .andExpect(status().isOk())
            .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mvc.perform(get("/api/v1/admin/users").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void userSearchTreatsWildcardsAsText() throws Exception {
        User administrator = createUser(true);
        User named = createUser(false);
        named.setDisplayName("100%_fan\\");
        users.saveAndFlush(named);
        createUser(false);

        for (String text : List.of("%", "_fan", "%_f", "\\")) {
            mvc.perform(get("/api/v1/admin/users").param("q", text)
                    .with(user(UserPrincipal.from(administrator))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(named.getId().toString()));
        }
    }

    private User createUser(boolean admin) {
        User user = new User();
        user.setEmail((admin ? "admin-" : "user-") + UUID.randomUUID() + "@example.com");
        user.setDisplayName(admin ? "Admin" : "User");
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.getRoles().add(role(admin ? "ADMIN" : "USER"));
        User saved = users.saveAndFlush(user);
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Role role(String name) {
        return roles.findByName(name).orElseGet(() -> roles.saveAndFlush(new Role(name)));
    }

    private static void assertLastAdminRequired(Runnable operation) {
        assertThat(org.assertj.core.api.Assertions.catchThrowable(operation::run))
            .isInstanceOfSatisfying(ConflictException.class, exception ->
                assertThat(exception.getCode()).isEqualTo(ErrorCode.LAST_ADMIN_REQUIRED));
    }
}
