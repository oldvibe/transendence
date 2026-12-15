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
    private static final UUID OTHER_USER_ID = UUID.randomUUID();
    private static final UUID REQUEST_ID = UUID.randomUUID();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FriendService friendService;

    @Test
    @WithUserDetails("alice@example.com")
    void sendRequestReturnsCreatedWithThePendingRequest() throws Exception {
        when(friendService.sendRequest(CURRENT_USER_ID, OTHER_USER_ID))
            .thenReturn(request(CURRENT_USER_ID, OTHER_USER_ID, FriendStatus.PENDING));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", OTHER_USER_ID))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(REQUEST_ID.toString()))
            .andExpect(jsonPath("$.requester.id").value(CURRENT_USER_ID.toString()))
            .andExpect(jsonPath("$.addressee.id").value(OTHER_USER_ID.toString()))
            .andExpect(jsonPath("$.status").value("PENDING"));

        verify(friendService).sendRequest(CURRENT_USER_ID, OTHER_USER_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void sendRequestRejectsYourselfWithBadRequest() throws Exception {
        when(friendService.sendRequest(CURRENT_USER_ID, CURRENT_USER_ID))
            .thenThrow(new BusinessException("userId: must not be the current user"));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", CURRENT_USER_ID))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void sendRequestReturnsConflictForADuplicateRequest() throws Exception {
        when(friendService.sendRequest(CURRENT_USER_ID, OTHER_USER_ID))
            .thenThrow(new ConflictException("userId: a friend request already exists"));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", OTHER_USER_ID))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void sendRequestReturnsNotFoundForAnUnknownUser() throws Exception {
        when(friendService.sendRequest(CURRENT_USER_ID, OTHER_USER_ID))
            .thenThrow(new ResourceNotFoundException("User", OTHER_USER_ID));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", OTHER_USER_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void sendRequestRejectsAMalformedUserId() throws Exception {
        mockMvc.perform(post("/api/v1/friends/requests/{userId}", "not-a-uuid"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void receivedRequestsDefaultToPending() throws Exception {
        when(friendService.getReceivedRequests(CURRENT_USER_ID, null))
            .thenReturn(List.of(request(OTHER_USER_ID, CURRENT_USER_ID, FriendStatus.PENDING)));

        mockMvc.perform(get("/api/v1/friends/requests/received"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(REQUEST_ID.toString()))
            .andExpect(jsonPath("$[0].requester.id").value(OTHER_USER_ID.toString()))
            .andExpect(jsonPath("$[0].status").value("PENDING"));

        verify(friendService).getReceivedRequests(CURRENT_USER_ID, null);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void receivedRequestsPassAnExplicitStatusThrough() throws Exception {
        when(friendService.getReceivedRequests(CURRENT_USER_ID, FriendStatus.REJECTED))
            .thenReturn(List.of(request(OTHER_USER_ID, CURRENT_USER_ID, FriendStatus.REJECTED)));

        mockMvc.perform(get("/api/v1/friends/requests/received").param("status", "REJECTED"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("REJECTED"));

        verify(friendService).getReceivedRequests(CURRENT_USER_ID, FriendStatus.REJECTED);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void receivedRequestsRejectAnUnknownStatus() throws Exception {
        mockMvc.perform(get("/api/v1/friends/requests/received").param("status", "NOPE"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void sentRequestsDefaultToPending() throws Exception {
        when(friendService.getSentRequests(CURRENT_USER_ID, null))
            .thenReturn(List.of(request(CURRENT_USER_ID, OTHER_USER_ID, FriendStatus.PENDING)));

        mockMvc.perform(get("/api/v1/friends/requests/sent"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].addressee.id").value(OTHER_USER_ID.toString()));

        verify(friendService).getSentRequests(CURRENT_USER_ID, null);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void acceptRequestReturnsTheNewFriend() throws Exception {
        when(friendService.acceptRequest(CURRENT_USER_ID, REQUEST_ID))
            .thenReturn(request(OTHER_USER_ID, CURRENT_USER_ID, FriendStatus.ACCEPTED));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", REQUEST_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(OTHER_USER_ID.toString()))
            .andExpect(jsonPath("$.displayName").value("Alice"));

        verify(friendService).acceptRequest(CURRENT_USER_ID, REQUEST_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void acceptRequestReturnsNotFoundWhenItIsNotAddressedToTheCaller() throws Exception {
        when(friendService.acceptRequest(CURRENT_USER_ID, REQUEST_ID))
            .thenThrow(new ResourceNotFoundException("FriendRequest", REQUEST_ID));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", REQUEST_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void acceptRequestRejectsANonPendingRequest() throws Exception {
        when(friendService.acceptRequest(CURRENT_USER_ID, REQUEST_ID))
            .thenThrow(new BusinessException("requestId: only a pending request can be accepted"));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", REQUEST_ID))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    @WithUserDetails("alice@example.com")
    void rejectRequestReturnsTheRejectedRequest() throws Exception {
        when(friendService.rejectRequest(CURRENT_USER_ID, REQUEST_ID))
            .thenReturn(request(OTHER_USER_ID, CURRENT_USER_ID, FriendStatus.REJECTED));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/reject", REQUEST_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));

        verify(friendService).rejectRequest(CURRENT_USER_ID, REQUEST_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void rejectRequestReturnsNotFoundWhenItIsNotAddressedToTheCaller() throws Exception {
        when(friendService.rejectRequest(CURRENT_USER_ID, REQUEST_ID))
            .thenThrow(new ResourceNotFoundException("FriendRequest", REQUEST_ID));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/reject", REQUEST_ID))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithUserDetails("alice@example.com")
    void getFriendsListsTheAuthenticatedUsersFriends() throws Exception {
        when(friendService.getFriends(CURRENT_USER_ID))
            .thenReturn(List.of(friendship(CURRENT_USER_ID, OTHER_USER_ID)));

        mockMvc.perform(get("/api/v1/friends"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(OTHER_USER_ID.toString()))
            .andExpect(jsonPath("$[0].displayName").value("Bob"))
            .andExpect(jsonPath("$[0].anonymous").value(false));

        verify(friendService).getFriends(CURRENT_USER_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void getFriendsReturnsAnEmptyListWhenThereAreNoFriends() throws Exception {
        when(friendService.getFriends(CURRENT_USER_ID)).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/friends"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    @WithUserDetails("alice@example.com")
    void removeFriendReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/friends/{userId}", OTHER_USER_ID))
            .andExpect(status().isNoContent());

        verify(friendService).removeFriend(CURRENT_USER_ID, OTHER_USER_ID);
    }

    @Test
    @WithUserDetails("alice@example.com")
    void removeFriendReturnsNotFoundWhenTheyAreNotFriends() throws Exception {
        doThrow(new ResourceNotFoundException("Friend", OTHER_USER_ID))
            .when(friendService).removeFriend(CURRENT_USER_ID, OTHER_USER_ID);

        mockMvc.perform(delete("/api/v1/friends/{userId}", OTHER_USER_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private static Friend request(UUID requesterId, UUID addresseeId, FriendStatus status) {
        Friend request = friendship(requesterId, addresseeId);
        request.setStatus(status);
        return request;
    }

    private static Friend friendship(UUID requesterId, UUID addresseeId) {
        Friend friendship = new Friend();
        ReflectionTestUtils.setField(friendship, "id", REQUEST_ID);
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
