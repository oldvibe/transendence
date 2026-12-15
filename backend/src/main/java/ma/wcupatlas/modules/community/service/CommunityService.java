package ma.wcupatlas.modules.community.service;

import java.util.*;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.community.dto.CommunityDtos;
import ma.wcupatlas.modules.community.entity.*;
import ma.wcupatlas.modules.community.repository.*;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import ma.wcupatlas.shared.exception.*;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CommunityService {

    private final CommunityChannelRepository channels;
    private final CommunityMemberRepository members;
    private final DiscussionRepository discussions;
    private final DiscussionReplyRepository replies;
    private final UserRepository users;
    private final CityRepository cities;

    public CommunityService(
        CommunityChannelRepository channels,
        CommunityMemberRepository members,
        DiscussionRepository discussions,
        DiscussionReplyRepository replies,
        UserRepository users,
        CityRepository cities
    ) {
        this.channels = channels;
        this.members = members;
        this.discussions = discussions;
        this.replies = replies;
        this.users = users;
        this.cities = cities;
    }

    public CommunityDtos.Channel create(
        UUID user,
        CommunityDtos.CreateChannel r
    ) {
        CommunityChannel c = new CommunityChannel();
        c.setName(r.name().trim());
        c.setDescription(blank(r.description()));
        c.setCreatedBy(users.getReferenceById(user));
        if (r.cityId() != null) c.setCity(
            cities
                .findById(r.cityId())
                .orElseThrow(() ->
                    new ResourceNotFoundException("City", r.cityId())
                )
        );
        c = channels.save(c);
        join(user, c.getId());
        return channel(c, user);
    }

    /** Lists every channel, oldest first. */
    @Transactional(readOnly = true)
    public PageResponse<CommunityDtos.Channel> list(UUID user, Pageable p) {
        return PageResponse.from(
            channels.findAll(WebPageables.withStableOrder(p)).map(c -> channel(c, user))
        );
    }

    public void join(UUID user, UUID channel) {
        requireChannel(channel);
        CommunityMemberRepository.MemberId id =
            new CommunityMemberRepository.MemberId(channel, user);
        if (!members.existsById(id)) members.save(
            new CommunityMemberRepository.Member(id)
        );
    }

    public void leave(UUID user, UUID channel) {
        requireChannel(channel);
        members.deleteByIdChannelIdAndIdUserId(channel, user);
    }

    public CommunityDtos.Discussion createDiscussion(
        UUID user,
        UUID channel,
        CommunityDtos.CreateDiscussion r
    ) {
        requireJoined(user, channel);
        Discussion d = new Discussion();
        d.setChannel(requireChannel(channel));
        d.setAuthor(users.getReferenceById(user));
        d.setTitle(r.title().trim());
        d.setBody(r.body().trim());
        return discussion(discussions.save(d));
    }

    /** Lists the visible discussions of a channel in the requested order. */
    @Transactional(readOnly = true)
    public PageResponse<CommunityDtos.Discussion> listDiscussions(
        UUID user,
        UUID channel,
        Pageable p
    ) {
        requireJoined(user, channel);
        return PageResponse.from(
            discussions
                .findByChannelIdAndDeletedAtIsNull(channel, WebPageables.withStableOrder(p))
                .map(this::discussion)
        );
    }

    @Transactional(readOnly = true)
    public CommunityDtos.DiscussionDetail getDiscussion(UUID user, UUID id) {
        Discussion d = discussions
            .findByIdAndDeletedAtIsNull(id)
            .orElseThrow(() -> new ResourceNotFoundException("Discussion", id));
        requireJoined(user, d.getChannel().getId());
        return new CommunityDtos.DiscussionDetail(
            discussion(d),
            replies
                .findByDiscussionIdAndDeletedAtIsNullOrderByCreatedAtAsc(id)
                .stream()
                .map(this::reply)
                .toList()
        );
    }

    public CommunityDtos.Reply reply(
        UUID user,
        UUID discussion,
        CommunityDtos.CreateReply r
    ) {
        Discussion d = discussions
            .findByIdAndDeletedAtIsNull(discussion)
            .orElseThrow(() ->
                new ResourceNotFoundException("Discussion", discussion)
            );
        requireJoined(user, d.getChannel().getId());
        DiscussionReply x = new DiscussionReply();
        x.setDiscussion(d);
        x.setAuthor(users.getReferenceById(user));
        x.setBody(r.body().trim());
        return reply(replies.save(x));
    }

    private CommunityChannel requireChannel(UUID id) {
        return channels
            .findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Channel", id));
    }

    private void requireJoined(UUID user, UUID channel) {
        if (
            !members.existsByIdChannelIdAndIdUserId(channel, user)
        ) throw new ForbiddenException(ErrorCode.JOIN_CONVERSATION_REQUIRED,
            "Join the channel before you can participate.");
    }

    private CommunityDtos.Channel channel(CommunityChannel c, UUID user) {
        return new CommunityDtos.Channel(
            c.getId(),
            c.getName(),
            c.getDescription(),
            c.getCity() == null ? null : c.getCity().getId(),
            c.getCity() == null ? null : c.getCity().getName(),
            c.getCreatedBy() == null ? null : c.getCreatedBy().getId(),
            c.getCreatedAt(),
            members.existsByIdChannelIdAndIdUserId(c.getId(), user)
        );
    }

    private CommunityDtos.Discussion discussion(Discussion d) {
        return new CommunityDtos.Discussion(
            d.getId(),
            d.getChannel().getId(),
            d.getAuthor().getId(),
            d.getAuthor().getDisplayName(),
            d.getTitle(),
            d.getBody(),
            d.getCreatedAt()
        );
    }

    private CommunityDtos.Reply reply(DiscussionReply r) {
        return new CommunityDtos.Reply(
            r.getId(),
            r.getAuthor().getId(),
            r.getAuthor().getDisplayName(),
            r.getBody(),
            r.getCreatedAt()
        );
    }

    private static String blank(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
