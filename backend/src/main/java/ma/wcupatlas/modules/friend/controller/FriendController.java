package ma.wcupatlas.modules.friend.controller;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.friend.dto.FriendDtos;
import ma.wcupatlas.modules.friend.service.FriendService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Friend management for the authenticated user. The user is always taken from
 * the security context, never from a request parameter, so a caller can only
 * manage their own friendships.
 */
@RestController
@RequestMapping("/api/friends")
public class FriendController {

    private final FriendService friendService;

    public FriendController(FriendService friendService) {
        this.friendService = friendService;
    }

    /** Adds {@code userId} as a friend of the authenticated user. */
    @PostMapping("/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendDtos.FriendResponse addFriend(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID userId
    ) {
        return FriendDtos.FriendResponse.from(
            friendService.addFriend(principal.userId(), userId),
            principal.userId()
        );
    }

    /** Removes {@code userId} from the authenticated user's friends. */
    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID userId
    ) {
        friendService.removeFriend(principal.userId(), userId);
    }

    /** Lists the authenticated user's accepted friends, newest first. */
    @GetMapping
    public List<FriendDtos.FriendResponse> getFriends(
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        UUID currentUserId = principal.userId();
        return friendService
            .getFriends(currentUserId)
            .stream()
            .map(friendship -> FriendDtos.FriendResponse.from(friendship, currentUserId))
            .toList();
    }
}
