package app.slotly.business;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Une plage de travail, ex. {@code {"dayOfWeek": "MONDAY", "startTime": "09:00", "endTime": "12:00"}}. */
record WorkingHoursRequest(
        @NotNull DayOfWeek dayOfWeek,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime) {

    // Règle qui porte sur deux champs : une annotation sur un seul champ ne suffit pas.
    // Le nom isEndTimeValid fait apparaître l'erreur sur "endTime" (voir ApiExceptionHandler).
    @AssertTrue(message = "l'heure de fin doit être après l'heure de début")
    boolean isEndTimeValid() {
        return startTime == null || endTime == null || endTime.isAfter(startTime);
    }
}
