package ma.wcupatlas.modules.trips.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import ma.wcupatlas.modules.trips.entity.TripItemType;

/** Request bodies of the trip endpoints (validated with Bean Validation in the controller). */
public final class TripRequests {

    private TripRequests() {}

    /** POST /api/v1/trips — every field is required. */
    public record Create(
        @NotBlank(message = "Trip title is required.") @Size(max = 120, message = "Keep the trip title at 120 characters or fewer.") String title,
        @NotNull UUID cityId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
    ) {}

    /** PATCH /api/v1/trips/{tripId} — a null field keeps its current value. */
    public record Update(
        @Size(max = 120, message = "Keep the trip title at 120 characters or fewer.") String title,
        LocalDate startDate,
        LocalDate endDate
    ) {}

    /** POST /api/v1/trips/{tripId}/items — {@code refId} is required except for NOTE items. */
    public record AddItem(
        @NotNull TripItemType type,
        UUID refId,
        @NotNull LocalDate date,
        LocalTime time,
        @Size(max = 4000) String note
    ) {}

    /**
     * PATCH /api/v1/trips/{tripId}/items/{itemId}.
     *
     * <p>A class instead of a record so the JSON setters can record whether
     * {@code time} and {@code note} were sent: sending {@code null} clears the
     * value, while leaving the field out keeps it. Omitted {@code date} or
     * {@code position} keep the current value.
     */
    public static class UpdateItem {
        private LocalDate date;
        private LocalTime time;
        @Size(max = 4000)
        private String note;
        private Integer position;
        private boolean timePresent;
        private boolean notePresent;

        /** New day for the item, or null to keep the current day. */
        public LocalDate date() { return date; }
        /** New time; only meaningful when {@link #timePresent()} is true. */
        public LocalTime time() { return time; }
        /** New note; only meaningful when {@link #notePresent()} is true. */
        public String note() { return note; }
        /** New zero-based position inside the item's day, or null to keep it. */
        public Integer position() { return position; }
        /** True when the request body contained {@code time} (even as null). */
        public boolean timePresent() { return timePresent; }
        /** True when the request body contained {@code note} (even as null). */
        public boolean notePresent() { return notePresent; }
        /** Called by Jackson for {@code date}. */
        public void setDate(LocalDate date) { this.date = date; }
        /** Called by Jackson for {@code time}; marks the field as present. */
        public void setTime(LocalTime time) { this.time = time; this.timePresent = true; }
        /** Called by Jackson for {@code note}; marks the field as present. */
        public void setNote(String note) { this.note = note; this.notePresent = true; }
        /** Called by Jackson for {@code position}. */
        public void setPosition(Integer position) { this.position = position; }
    }
}
