package ma.wcupatlas.modules.friend.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.friend.service.FriendService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.GlobalExceptionHandler;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.localization.ApiLanguageResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(FriendController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({
    GlobalExceptionHandler.class,
    FriendControllerTest.UserDetailsConfig.class,
    ApiLanguageResolver.class
})
class FriendControllerTest {

    private static final UUID CURRENT_USER_ID = UUID.randomUUID();
    private static final UUID FRIEND_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FriendService friendService;

    @Test
    @WithUserDetails("alice@example.com")
    void getFriendsListsTheAuthenticatedUsersFriends() throws Exception {
        when(friendService.getFriends(CURRENT_USER_ID))
            .thenReturn(List.of(friendship(CURRENT_USER_ID, FRIEND_ID)));

        mockMvc.perform(get("/api/friends"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(FRIEND_ID.toString()))
            .andExpect(jsonPath("$[0].displayName").value("Bob"))
            .andExpect(jsonPath("$[0].anonymous").value(false));

        verify(friendService).getFriends(CURRENT_USER_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void getFriendsResolvesTheOtherUserWhenTheFriendshipWasReceived() throws Exception {
        when(friendService.getFriends(CURRENT_USER_ID))
            .thenReturn(List.of(friendship(FRIEND_ID, CURRENT_USER_ID)));

        mockMvc.perform(get("/api/friends"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(FRIEND_ID.toString()))
            .andExpect(jsonPath("$[0].displayName").value("Alice"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void getFriendsReturnsAnEmptyListWhenThereAreNoFriends() throws Exception {
        when(friendService.getFriends(CURRENT_USER_ID)).thenReturn(List.of());

        mockMvc.perform(get("/api/friends"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @WithUserDetails("alice@example.com")
    void addFriendReturnsCreatedWithTheFriendSummary() throws Exception {
        when(friendService.addFriend(CURRENT_USER_ID, FRIEND_ID))
            .thenReturn(friendship(CURRENT_USER_ID, FRIEND_ID));

        mockMvc.perform(post("/api/friends/{userId}", FRIEND_ID))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(FRIEND_ID.toString()))
            .andExpect(jsonPath("$.displayName").value("Bob"));

        verify(friendService).addFriend(CURRENT_USER_ID, FRIEND_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void addFriendRejectsAddingYourselfWithBadRequest() throws Exception {
        when(friendService.addFriend(CURRENT_USER_ID, CURRENT_USER_ID))
            .thenThrow(new BusinessException("friendId: must not be the current user"));

        mockMvc.perform(post("/api/friends/{userId}", CURRENT_USER_ID))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void addFriendReturnsConflictForAnExistingFriendship() throws Exception {
        when(friendService.addFriend(CURRENT_USER_ID, FRIEND_ID))
            .thenThrow(new ConflictException("friendId: already a friend"));

        mockMvc.perform(post("/api/friends/{userId}", FRIEND_ID))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void addFriendReturnsNotFoundForAnUnknownUser() throws Exception {
        when(friendService.addFriend(CURRENT_USER_ID, FRIEND_ID))
            .thenThrow(new ResourceNotFoundException("User", FRIEND_ID));

        mockMvc.perform(post("/api/friends/{userId}", FRIEND_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void addFriendRejectsAMalformedUserId() throws Exception {
        mockMvc.perform(post("/api/friends/{userId}", "not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void removeFriendReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/friends/{userId}", FRIEND_ID))
            .andExpect(status().isNoContent());

        verify(friendService).removeFriend(CURRENT_USER_ID, FRIEND_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void removeFriendReturnsNotFoundWhenTheyAreNotFriends() throws Exception {
        doThrow(new ResourceNotFoundException("Friend", FRIEND_ID))
            .when(friendService).removeFriend(CURRENT_USER_ID, FRIEND_ID);

        mockMvc.perform(delete("/api/friends/{userId}", FRIEND_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private static Friend friendship(UUID requesterId, UUID addresseeId) {
        Friend friendship = new Friend();
        friendship.setRequester(user(requesterId, "Alice"));
        friendship.setAddressee(user(addresseeId, "Bob"));
        friendship.setStatus(FriendStatus.ACCEPTED);
        return friendship;
    }

    private static User user(UUID id, String displayName) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setDisplayName(displayName);
        return user;
    }

    @TestConfiguration
    static class UserDetailsConfig {

        @Bean
        UserDetailsService testUserDetailsService() {
            UserPrincipal principal = new UserPrincipal(
                CURRENT_USER_ID,
                "alice@example.com",
                "password",
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
            return username -> principal;
        }
    }
}
