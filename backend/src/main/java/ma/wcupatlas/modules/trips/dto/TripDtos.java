package ma.wcupatlas.modules.trips.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.TripItemType;

/** Response shapes of the trip endpoints (docs/atlasmatch-trips-contract.md §4). */
public final class TripDtos {

    private TripDtos() {}

    public record Summary(
        UUID id,
        String title,
        UUID cityId,
        String cityName,
        LocalDate startDate,
        LocalDate endDate,
        NextMatch nextMatch,
        String hotelName,
        long itemCount
    ) {}

    public record NextMatch(
        UUID id,
        String homeTeam,
        String awayTeam,
        Instant kickoffAt,
        String stadiumName
    ) {}

    public record Detail(
        UUID id,
        String title,
        UUID cityId,
        String cityName,
        LocalDate startDate,
        LocalDate endDate,
        List<Day> days,
        OffsetDateTime updatedAt
    ) {}

    public record Day(LocalDate date, List<Item> items) {}

    public record Item(
        UUID id,
        TripItemType type,
        UUID refId,
        String title,
        String subtitle,
        String imageUrl,
        String placeType,
        LocalDate date,
        LocalTime time,
        int position,
        String note
    ) {}
}
