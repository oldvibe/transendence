package ma.wcupatlas.modules.reviews;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import jakarta.validation.Validation;
import ma.wcupatlas.modules.cities.repository.CityRepository;
import ma.wcupatlas.modules.hotels.repository.HotelRepository;
import ma.wcupatlas.modules.matches.repository.MatchRepository;
import ma.wcupatlas.modules.places.repository.PlaceRepository;
import ma.wcupatlas.modules.restaurants.repository.RestaurantRepository;
import ma.wcupatlas.modules.reviews.dto.ReviewDtos;
import ma.wcupatlas.modules.reviews.entity.ReviewTargetType;
import ma.wcupatlas.modules.reviews.repository.ReviewRepository;
import ma.wcupatlas.modules.reviews.service.ReviewService;
import ma.wcupatlas.modules.transport.repository.TransportOptionRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;

class ReviewServiceTest {
    private final ReviewRepository reviews = mock(ReviewRepository.class);
    private final CityRepository cities = mock(CityRepository.class);
    private final ReviewService service = new ReviewService(reviews, mock(UserRepository.class), cities,
        mock(MatchRepository.class), mock(HotelRepository.class), mock(RestaurantRepository.class),
        mock(TransportOptionRepository.class), mock(PlaceRepository.class));
    private final UUID user = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private final ReviewDtos.Create request = new ReviewDtos.Create(ReviewTargetType.CITY, target,
        new BigDecimal("4.0"), null, null, null, null);

    @Test
    void rejectsRatingsOutsideRangeOrWithExcessPrecision() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var excessivePrecision = new ReviewDtos.Create(ReviewTargetType.CITY, target,
                new BigDecimal("4.55"), null, null, null, null);
            var outOfRange = new ReviewDtos.Create(ReviewTargetType.CITY, target,
                new BigDecimal("5.1"), null, null, null, null);
            org.assertj.core.api.Assertions.assertThat(validator.validate(excessivePrecision)).isNotEmpty();
            org.assertj.core.api.Assertions.assertThat(validator.validate(outOfRange)).isNotEmpty();
            org.assertj.core.api.Assertions.assertThat(validator.validate(request)).isEmpty();
        }
    }

    @Test
    void rejectsUnknownTarget() {
        when(cities.existsById(target)).thenReturn(false);
        assertThatThrownBy(() -> service.create(user, request)).isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(reviews);
    }

    @Test
    void rejectsDuplicateReview() {
        when(cities.existsById(target)).thenReturn(true);
        when(reviews.existsByOwnerIdAndTargetTypeAndTargetId(user, ReviewTargetType.CITY, target)).thenReturn(true);
        assertThatThrownBy(() -> service.create(user, request)).isInstanceOf(ConflictException.class);
        verify(reviews, never()).save(any());
    }

    @Test
    void anotherUsersReviewCannotBeModified() {
        UUID reviewId = UUID.randomUUID();
        when(reviews.findByIdAndOwnerId(reviewId, user)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.update(user, reviewId, new ReviewDtos.Update(null, null, null, null, "changed")))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}
