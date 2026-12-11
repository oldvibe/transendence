package ma.wcupatlas.modules.admin.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import ma.wcupatlas.modules.admin.dto.AdminUserDto;
import ma.wcupatlas.modules.admin.dto.ModerationItemDto;
import ma.wcupatlas.modules.admin.dto.ModerationType;
import ma.wcupatlas.modules.admin.dto.UpdateAccountStatusRequest;
import ma.wcupatlas.modules.admin.dto.UpdateModerationRequest;
import ma.wcupatlas.modules.admin.dto.UpdateUserRolesRequest;
import ma.wcupatlas.modules.admin.service.AdminService;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@Validated
@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Administration of users and moderated content")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @GetMapping("/users")
    @Operation(summary = "Search users")
    public PageResponse<AdminUserDto> users(
        @RequestParam(required = false) @Size(max = 100) String q,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) @Size(max = 40) String sort
    ) {
        Pageable pageable = WebPageables.of(
            page, size, sort == null ? "createdAt,desc" : sort,
            "createdAt", "email", "displayName", "enabled", "id");
        return service.listUsers(q, pageable);
    }

    @GetMapping("/users/{userId}")
    @Operation(summary = "View a user")
    public AdminUserDto user(@PathVariable UUID userId) {
        return service.getUser(userId);
    }

    @PatchMapping("/users/{userId}/status")
    @Operation(summary = "Enable or disable a user account")
    public AdminUserDto status(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID userId,
        @Valid @RequestBody UpdateAccountStatusRequest request
    ) {
        return service.setEnabled(principal.userId(), userId, request.enabled());
    }

    @PatchMapping("/users/{userId}/roles")
    @Operation(summary = "Replace a user's roles")
    public AdminUserDto roles(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID userId,
        @Valid @RequestBody UpdateUserRolesRequest request
    ) {
        return service.setRoles(principal.userId(), userId, request.roles());
    }

    @DeleteMapping("/users/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a user")
    public void deleteUser(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable UUID userId
    ) {
        service.deleteUser(principal.userId(), userId);
    }

    @GetMapping("/moderation")
    @Operation(summary = "List content for moderation")
    public PageResponse<ModerationItemDto> moderation(
        @RequestParam ModerationType type,
        @RequestParam(required = false) Boolean hidden,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(required = false) @Size(max = 40) String sort
    ) {
        Pageable pageable = WebPageables.of(
            page, size, sort == null ? "createdAt,desc" : sort, "createdAt", "id");
        return service.listModeration(type, hidden, pageable);
    }

    @PatchMapping("/moderation/{type}/{contentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Hide or restore content")
    public void moderate(
        @PathVariable ModerationType type,
        @PathVariable UUID contentId,
        @Valid @RequestBody UpdateModerationRequest request
    ) {
        service.setHidden(type, contentId, request.hidden());
    }
}
