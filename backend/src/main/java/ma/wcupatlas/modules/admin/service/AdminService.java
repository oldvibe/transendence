package ma.wcupatlas.modules.admin.service;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import ma.wcupatlas.modules.admin.dto.AdminUserDto;
import ma.wcupatlas.modules.admin.dto.ModerationItemDto;
import ma.wcupatlas.modules.admin.dto.ModerationType;
import ma.wcupatlas.modules.auth.security.SignInsEndedEvent;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.community.entity.Discussion;
import ma.wcupatlas.modules.community.entity.DiscussionReply;
import ma.wcupatlas.modules.community.repository.CommunityChannelRepository;
import ma.wcupatlas.modules.community.repository.DiscussionReplyRepository;
import ma.wcupatlas.modules.community.repository.DiscussionRepository;
import ma.wcupatlas.modules.media.ImageUploadService;
import ma.wcupatlas.modules.trips.entity.Trip;
import ma.wcupatlas.modules.trips.repository.TripRepository;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.persistence.LikePatterns;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    private static final String ADMIN_ROLE = "ADMIN";

    private final UserRepository users;
    private final RoleRepository roles;
    private final TripRepository trips;
    private final ChatMessageRepository messages;
    private final DiscussionRepository discussions;
    private final DiscussionReplyRepository replies;
    private final CommunityChannelRepository channels;
    private final ImageUploadService images;
    private final ApplicationEventPublisher events;

    public AdminService(
        UserRepository users,
        RoleRepository roles,
        TripRepository trips,
        ChatMessageRepository messages,
        DiscussionRepository discussions,
        DiscussionReplyRepository replies,
        CommunityChannelRepository channels,
        ImageUploadService images,
        ApplicationEventPublisher events
    ) {
        this.users = users;
        this.roles = roles;
        this.trips = trips;
        this.messages = messages;
        this.discussions = discussions;
        this.replies = replies;
        this.channels = channels;
        this.images = images;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminUserDto> listUsers(String query, Pageable pageable) {
        String normalized = query == null || query.isBlank() ? "" : LikePatterns.escape(query.trim());
        return PageResponse.from(users.searchForAdmin(normalized, pageable).map(AdminUserDto::from));
    }

    @Transactional(readOnly = true)
    public AdminUserDto getUser(UUID userId) {
        return AdminUserDto.from(findUser(userId));
    }

    @Transactional
    public AdminUserDto setEnabled(UUID actorId, UUID targetId, boolean enabled) {
        User target = lockUser(targetId);
        lockAdminRole();
        if (actorId.equals(targetId) && !enabled) {
            throw selfLockout();
        }
        if (target.isEnabled() && !enabled && hasRole(target, ADMIN_ROLE)) {
            requireAnotherEnabledAdmin();
        }
        target.setEnabled(enabled);
        if (!enabled) {
            events.publishEvent(new SignInsEndedEvent(targetId));
        }
        return AdminUserDto.from(target);
    }

    @Transactional
    public AdminUserDto setRoles(UUID actorId, UUID targetId, List<String> requestedRoles) {
        User target = lockUser(targetId);
        Role adminRole = lockAdminRole();
        if (requestedRoles.size() != new HashSet<>(requestedRoles).size()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Role values must not be repeated.");
        }

        Set<Role> updatedRoles = new HashSet<>();
        for (String roleName : requestedRoles) {
            Role role = ADMIN_ROLE.equals(roleName)
                ? adminRole
                : roles.findByName(roleName).orElseThrow(() ->
                    new BusinessException(ErrorCode.VALIDATION_ERROR, "Unknown role."));
            updatedRoles.add(role);
        }

        boolean removesAdmin = hasRole(target, ADMIN_ROLE) && !updatedRoles.contains(adminRole);
        if (actorId.equals(targetId) && removesAdmin) {
            throw selfLockout();
        }
        if (target.isEnabled() && removesAdmin) {
            requireAnotherEnabledAdmin();
        }
        target.getRoles().clear();
        target.getRoles().addAll(updatedRoles);
        return AdminUserDto.from(target);
    }

    @Transactional
    public void deleteUser(UUID actorId, UUID targetId) {
        User target = lockUser(targetId);
        lockAdminRole();
        if (actorId.equals(targetId)) {
            throw selfLockout();
        }
        if (hasRole(target, ADMIN_ROLE)) {
            long enabledAdminCount = users.countByRoles_NameAndEnabledTrue(ADMIN_ROLE);
            long adminsRemoved = target.isEnabled() ? 1 : 0;
            if (enabledAdminCount <= adminsRemoved) {
                throw lastAdminRequired();
            }
        }
        channels.findByCreatedById(targetId).forEach(channel -> channel.setCreatedBy(null));
        channels.flush();
        images.delete("avatar", targetId);
        users.delete(target);
        events.publishEvent(new SignInsEndedEvent(targetId));
    }

    @Transactional(readOnly = true)
    public PageResponse<ModerationItemDto> listModeration(
            ModerationType type,
            Boolean hidden,
            Pageable pageable) {
        return PageResponse.from(moderationPage(type, hidden, pageable));
    }

    @Transactional
    public void setHidden(ModerationType type, UUID contentId, boolean hidden) {
        Instant hiddenAt = hidden ? Instant.now() : null;
        switch (type) {
            case TRIP -> trips.findById(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Trip", contentId))
                .setDeletedAt(hiddenAt);
            case CHAT_MESSAGE -> messages.findById(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat message", contentId))
                .setDeletedAt(hiddenAt);
            case DISCUSSION -> discussions.findById(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Discussion", contentId))
                .setDeletedAt(hiddenAt);
            case DISCUSSION_REPLY -> replies.findById(contentId)
                .orElseThrow(() -> new ResourceNotFoundException("Discussion reply", contentId))
                .setDeletedAt(hiddenAt);
        }
    }

    private Page<ModerationItemDto> moderationPage(
            ModerationType type,
            Boolean hidden,
            Pageable pageable) {
        return switch (type) {
            case TRIP -> trips.findForModeration(hidden, pageable).map(this::tripDto);
            case CHAT_MESSAGE -> messages.findForModeration(hidden, pageable).map(this::messageDto);
            case DISCUSSION -> discussions.findForModeration(hidden, pageable).map(this::discussionDto);
            case DISCUSSION_REPLY -> replies.findForModeration(hidden, pageable).map(this::replyDto);
        };
    }

    private ModerationItemDto tripDto(Trip trip) {
        return new ModerationItemDto(
            trip.getId(), ModerationType.TRIP, trip.getTitle(), trip.getTitle(),
            trip.getOwner().getId(), displayName(trip.getOwner()), trip.getCreatedAt(), trip.getDeletedAt());
    }

    private ModerationItemDto messageDto(ChatMessage message) {
        return new ModerationItemDto(
            message.getId(), ModerationType.CHAT_MESSAGE, null, message.getContent(),
            message.getSender().getId(), displayName(message.getSender()), message.getCreatedAt(),
            message.getDeletedAt());
    }

    private ModerationItemDto discussionDto(Discussion discussion) {
        return new ModerationItemDto(
            discussion.getId(), ModerationType.DISCUSSION, discussion.getTitle(), discussion.getBody(),
            discussion.getAuthor().getId(), displayName(discussion.getAuthor()), discussion.getCreatedAt(),
            discussion.getDeletedAt());
    }

    private ModerationItemDto replyDto(DiscussionReply reply) {
        return new ModerationItemDto(
            reply.getId(), ModerationType.DISCUSSION_REPLY, null, reply.getBody(),
            reply.getAuthor().getId(), displayName(reply.getAuthor()), reply.getCreatedAt(), reply.getDeletedAt());
    }

    private static String displayName(User user) {
        return user.getDisplayName() == null ? user.getEmail() : user.getDisplayName();
    }

    private User findUser(UUID userId) {
        return users.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private User lockUser(UUID userId) {
        return users.findByIdForUpdate(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private Role lockAdminRole() {
        return roles.findByNameForUpdate(ADMIN_ROLE)
            .orElseThrow(() -> new BusinessException(ErrorCode.CONFLICT, "The ADMIN role is not configured."));
    }

    private void requireAnotherEnabledAdmin() {
        if (users.countByRoles_NameAndEnabledTrue(ADMIN_ROLE) <= 1) {
            throw lastAdminRequired();
        }
    }

    private static boolean hasRole(User user, String roleName) {
        return user.getRoles().stream().anyMatch(role -> roleName.equals(role.getName()));
    }

    private static ConflictException selfLockout() {
        return new ConflictException(
            ErrorCode.ADMIN_SELF_LOCKOUT,
            LocalizedMessage.of("error.admin.selfLockout"));
    }

    private static ConflictException lastAdminRequired() {
        return new ConflictException(
            ErrorCode.LAST_ADMIN_REQUIRED,
            LocalizedMessage.of("error.admin.lastAdminRequired"));
    }
}
