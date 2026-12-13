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
        @NotBlank(message = "Trip title is required.") @Size(max = 120, message = "Keep the trip title at 120 characters or fewer.") String title,
        @NotNull UUID cityId,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate
    ) {}

    public record Update(
        @Size(max = 120, message = "Keep the trip title at 120 characters or fewer.") String title,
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

    public static class UpdateItem {
        private LocalDate date;
        private LocalTime time;
        @Size(max = 4000)
        private String note;
        private Integer position;
        private boolean timePresent;
        private boolean notePresent;

        public LocalDate date() { return date; }
        public LocalTime time() { return time; }
        public String note() { return note; }
        public Integer position() { return position; }
        public boolean timePresent() { return timePresent; }
        public boolean notePresent() { return notePresent; }
        public void setDate(LocalDate date) { this.date = date; }
        public void setTime(LocalTime time) { this.time = time; this.timePresent = true; }
        public void setNote(String note) { this.note = note; this.notePresent = true; }
        public void setPosition(Integer position) { this.position = position; }
    }
}
