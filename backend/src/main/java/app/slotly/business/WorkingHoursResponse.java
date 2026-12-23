package app.slotly.business;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

record WorkingHoursResponse(
        UUID id,
        UUID staffId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime) {

    static WorkingHoursResponse from(WorkingHours hours) {
        return new WorkingHoursResponse(
                hours.getId(),
                hours.getStaff().getId(),
                hours.getDayOfWeek(),
                hours.getStartTime(),
                hours.getEndTime());
    }
}
