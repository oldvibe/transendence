package ma.wcupatlas.modules.reviews.service;

import java.util.*;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.reviews.dto.ReviewDtos;
import ma.wcupatlas.modules.reviews.entity.*;
import ma.wcupatlas.modules.reviews.repository.ReviewRepository;
import ma.wcupatlas.modules.transport.repository.TransportOptionRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ReviewService {

    private final ReviewRepository repo;
    private final UserRepository users;
    private final CityRepository cities;
    private final MatchRepository matches;
    private final HotelRepository hotels;
    private final RestaurantRepository restaurants;
    private final TransportOptionRepository transport;
    private final PlaceRepository places;

    public ReviewService(
        ReviewRepository repo,
        UserRepository users,
        CityRepository cities,
        MatchRepository matches,
        HotelRepository hotels,
        RestaurantRepository restaurants,
        TransportOptionRepository transport,
        PlaceRepository places
    ) {
        this.repo = repo;
        this.users = users;
        this.cities = cities;
        this.matches = matches;
        this.hotels = hotels;
        this.restaurants = restaurants;
        this.transport = transport;
        this.places = places;
    }

    public ReviewDtos.Response create(UUID owner, ReviewDtos.Create r) {
        exists(r.targetType(), r.targetId());
        if (
            repo.existsByOwnerIdAndTargetTypeAndTargetId(
                owner,
                r.targetType(),
                r.targetId()
            )
        ) throw new ConflictException("You already reviewed this resource");
        Review x = new Review();
        x.setOwner(users.getReferenceById(owner));
        x.setTargetType(r.targetType());
        x.setTargetId(r.targetId());
        apply(
            x,
            r.overallRating(),
            r.locationRating(),
            r.valueRating(),
            r.transportRating(),
            r.comment()
        );
        return dto(repo.save(x));
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewDtos.Response> list(
        ReviewTargetType t,
        UUID id,
        Pageable p
    ) {
        exists(t, id);
        return PageResponse.from(
            repo.findByTargetTypeAndTargetId(t, id, p).map(this::dto)
        );
    }

    public ReviewDtos.Response update(
        UUID owner,
        UUID id,
        ReviewDtos.Update r
    ) {
        Review x = repo
            .findByIdAndOwnerId(id, owner)
            .orElseThrow(() -> new ResourceNotFoundException("Review", id));
        apply(
            x,
            r.overallRating() == null
                ? x.getOverallRating()
                : r.overallRating(),
            r.locationRating(),
            r.valueRating(),
            r.transportRating(),
            r.comment()
        );
        return dto(x);
    }

    public void delete(UUID owner, UUID id) {
        repo.delete(
            repo
                .findByIdAndOwnerId(id, owner)
                .orElseThrow(() -> new ResourceNotFoundException("Review", id))
        );
    }

    private void exists(ReviewTargetType t, UUID id) {
        boolean ok = switch (t) {
            case CITY -> cities.existsById(id);
            case MATCH -> matches.existsById(id);
            case HOTEL -> hotels.existsById(id);
            case RESTAURANT -> restaurants.existsById(id);
            case TRANSPORT -> transport.existsById(id);
            case PLACE -> places.existsById(id);
        };
        if (!ok) throw new ResourceNotFoundException(t.name(), id);
    }

    private void apply(
        Review x,
        java.math.BigDecimal overall,
        java.math.BigDecimal location,
        java.math.BigDecimal value,
        java.math.BigDecimal transportRating,
        String comment
    ) {
        x.setOverallRating(overall);
        if (location != null) x.setLocationRating(location);
        if (value != null) x.setValueRating(value);
        if (transportRating != null) x.setTransportRating(transportRating);
        if (comment != null) x.setComment(comment.trim());
    }

    private ReviewDtos.Response dto(Review x) {
        return new ReviewDtos.Response(
            x.getId(),
            x.getOwner().getId(),
            x.getTargetType(),
            x.getTargetId(),
            x.getOverallRating(),
            x.getLocationRating(),
            x.getValueRating(),
            x.getTransportRating(),
            x.getComment(),
            x.getCreatedAt(),
            x.getUpdatedAt()
        );
    }
}
