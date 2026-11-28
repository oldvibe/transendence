package ma.wcupatlas.modules.reviews.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;
import ma.wcupatlas.modules.reviews.entity.ReviewTargetType;

public final class ReviewDtos {

    private ReviewDtos() {}

    public record Create(
        @NotNull ReviewTargetType targetType,
        @NotNull UUID targetId,
        @NotNull @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal overallRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal locationRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal valueRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal transportRating,
        @Size(max = 4000) String comment
    ) {}

    public record Update(
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal overallRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal locationRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal valueRating,
        @DecimalMin("1.0") @DecimalMax("5.0") @Digits(integer = 1, fraction = 1) BigDecimal transportRating,
        @Size(max = 4000) String comment
    ) {}

    public record Response(
        UUID id,
        UUID authorId,
        ReviewTargetType targetType,
        UUID targetId,
        BigDecimal overallRating,
        BigDecimal locationRating,
        BigDecimal valueRating,
        BigDecimal transportRating,
        String comment,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) {}
}
