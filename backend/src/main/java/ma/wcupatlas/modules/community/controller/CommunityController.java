package ma.wcupatlas.modules.community.controller;

import jakarta.validation.Valid;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.community.dto.CommunityDtos;
import ma.wcupatlas.modules.community.service.CommunityService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/community")
public class CommunityController {

    private final CommunityService service;

    public CommunityController(CommunityService service) {
        this.service = service;
    }

    @PostMapping("/channels")
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityDtos.Channel create(
        @AuthenticationPrincipal UserPrincipal p,
        @Valid @RequestBody CommunityDtos.CreateChannel r
    ) {
        return service.create(p.userId(), r);
    }

    @GetMapping("/channels")
    public PageResponse<CommunityDtos.Channel> list(
        @AuthenticationPrincipal UserPrincipal p,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.list(p.userId(), WebPageables.of(page, size, null));
    }

    @PostMapping("/channels/{channelId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void join(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId
    ) {
        service.join(p.userId(), channelId);
    }

    @DeleteMapping("/channels/{channelId}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leave(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId
    ) {
        service.leave(p.userId(), channelId);
    }

    @PostMapping("/channels/{channelId}/discussions")
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityDtos.Discussion discuss(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId,
        @Valid @RequestBody CommunityDtos.CreateDiscussion r
    ) {
        return service.createDiscussion(p.userId(), channelId, r);
    }

    @GetMapping("/channels/{channelId}/discussions")
    public PageResponse<CommunityDtos.Discussion> discussions(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.listDiscussions(
            p.userId(),
            channelId,
            WebPageables.of(page, size, "createdAt,desc", "createdAt")
        );
    }

    @GetMapping("/discussions/{discussionId}")
    public CommunityDtos.DiscussionDetail discussion(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID discussionId
    ) {
        return service.getDiscussion(p.userId(), discussionId);
    }

    @PostMapping("/discussions/{discussionId}/replies")
    @ResponseStatus(HttpStatus.CREATED)
    public CommunityDtos.Reply reply(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID discussionId,
        @Valid @RequestBody CommunityDtos.CreateReply r
    ) {
        return service.reply(p.userId(), discussionId, r);
    }
}
