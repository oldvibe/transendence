package ma.wcupatlas.modules.trips.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.TripItemType;

public final class TripRequests {

    private TripRequests() {}

    public record Create(
        @NotBlank @Size(max = 120) String title,
        @NotNull UUID cityId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
    ) {}

    public record Update(
        @Size(max = 120) String title,
        LocalDate startDate,
        LocalDate endDate
    ) {}

    public record AddItem(
        @NotNull TripItemType type,
        UUID refId,
        @NotNull LocalDate date,
        LocalTime time,
        @Size(max = 4000) String note
    ) {}

    public record UpdateItem(
        LocalDate date,
        LocalTime time,
        @Size(max = 4000) String note,
        Integer position
    ) {}
}
