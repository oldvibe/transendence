package ma.wcupatlas.modules.friend.controller;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.friend.dto.FriendDtos;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.friend.service.FriendService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
<<<<<<< ours
// 7 endpoints: send request, accept request, reject request, get received requests, get sent requests, get friends, remove friend
=======

>>>>>>> theirs
@RestController
@RequestMapping("/api/v1/friends")
public class FriendController 
{

    private final FriendService friendService;

    public FriendController(FriendService friendService) 
    {
        this.friendService = friendService;
    }

    @PostMapping("/requests/{userId}")
    @ResponseStatus(HttpStatus.CREATED)
    public FriendDtos.FriendRequestResponse sendRequest(@AuthenticationPrincipal UserPrincipal principal,@PathVariable UUID userId) 
    {
        return FriendDtos.FriendRequestResponse.from(friendService.sendRequest(principal.userId(), userId));
    }

    @GetMapping("/requests/received")
    public List<FriendDtos.FriendRequestResponse> getReceivedRequests(@AuthenticationPrincipal UserPrincipal principal,@RequestParam(required = false) FriendStatus status) 
    {
        return friendService
            .getReceivedRequests(principal.userId(), status)
            .stream()
            .map(FriendDtos.FriendRequestResponse::from)
            .toList();
    }

    @GetMapping("/requests/sent")
    public List<FriendDtos.FriendRequestResponse> getSentRequests(@AuthenticationPrincipal UserPrincipal principal,@RequestParam(required = false) FriendStatus status) 
    {
        return friendService
            .getSentRequests(principal.userId(), status)
            .stream()
            .map(FriendDtos.FriendRequestResponse::from)
            .toList();
    }

    @PostMapping("/requests/{requestId}/accept")
    public FriendDtos.FriendResponse acceptRequest(@AuthenticationPrincipal UserPrincipal principal,@PathVariable UUID requestId
    ) 
    {
        UUID currentUserId = principal.userId();
        return FriendDtos.FriendResponse.from(friendService.acceptRequest(currentUserId, requestId),currentUserId);
    }

    @PostMapping("/requests/{requestId}/reject")
    public FriendDtos.FriendRequestResponse rejectRequest(@AuthenticationPrincipal UserPrincipal principal,@PathVariable UUID requestId) 
    {
        return FriendDtos.FriendRequestResponse.from(friendService.rejectRequest(principal.userId(), requestId));
    }

    @GetMapping
    public List<FriendDtos.FriendResponse> getFriends(@AuthenticationPrincipal UserPrincipal principal) 
    {
        UUID currentUserId = principal.userId();
        return friendService
            .getFriends(currentUserId)
            .stream()
            .map(friendship -> FriendDtos.FriendResponse.from(friendship, currentUserId))
            .toList();
    }

    @DeleteMapping("/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFriend(@AuthenticationPrincipal UserPrincipal principal,@PathVariable UUID userId)
    {
        friendService.removeFriend(principal.userId(), userId);
    }
}
