package app.slotly.business;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface WorkingHoursRepository extends JpaRepository<WorkingHours, UUID> {

    List<WorkingHours> findByStaffIdOrderByDayOfWeekAscStartTimeAsc(UUID staffId);

    List<WorkingHours> findByStaffIdAndDayOfWeek(UUID staffId, DayOfWeek dayOfWeek);

    Optional<WorkingHours> findByIdAndStaffId(UUID id, UUID staffId);
}
