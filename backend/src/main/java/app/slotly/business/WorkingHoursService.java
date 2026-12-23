package app.slotly.business;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Règles métier des horaires : deux plages d'un même jour ne peuvent pas se chevaucher. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class WorkingHoursService {

    private final WorkingHoursRepository workingHours;
    private final StaffRepository staffMembers;

    List<WorkingHoursResponse> list(UUID businessId, UUID staffId) {
        findStaff(businessId, staffId);
        return workingHours.findByStaffIdOrderByDayOfWeekAscStartTimeAsc(staffId).stream()
                .map(WorkingHoursResponse::from)
                .toList();
    }

    WorkingHoursResponse get(UUID businessId, UUID staffId, UUID id) {
        return WorkingHoursResponse.from(find(businessId, staffId, id));
    }

    @Transactional
    WorkingHoursResponse create(UUID businessId, UUID staffId, WorkingHoursRequest request) {
        Staff staff = findStaff(businessId, staffId);
        checkNoOverlap(staffId, null, request);
        WorkingHours hours = new WorkingHours(
                staff, request.dayOfWeek(), request.startTime(), request.endTime());
        return WorkingHoursResponse.from(workingHours.save(hours));
    }

    @Transactional
    WorkingHoursResponse update(UUID businessId, UUID staffId, UUID id, WorkingHoursRequest request) {
        WorkingHours hours = find(businessId, staffId, id);
        checkNoOverlap(staffId, id, request);
        hours.setDayOfWeek(request.dayOfWeek());
        hours.setStartTime(request.startTime());
        hours.setEndTime(request.endTime());
        // Pas de save() : l'entité est suivie par Hibernate, qui enregistre à la fin de la transaction.
        return WorkingHoursResponse.from(hours);
    }

    @Transactional
    void delete(UUID businessId, UUID staffId, UUID id) {
        workingHours.delete(find(businessId, staffId, id));
    }

    /** @param ignoredId la plage en cours de modification, à ne pas comparer avec elle-même */
    private void checkNoOverlap(UUID staffId, UUID ignoredId, WorkingHoursRequest request) {
        boolean overlaps = workingHours.findByStaffIdAndDayOfWeek(staffId, request.dayOfWeek()).stream()
                .filter(other -> !other.getId().equals(ignoredId))
                // Comparaisons strictes : 09:00-12:00 puis 12:00-14:00 est autorisé.
                .anyMatch(other -> request.startTime().isBefore(other.getEndTime())
                        && other.getStartTime().isBefore(request.endTime()));
        if (overlaps) {
            throw new ConflictException("Cette plage chevauche une autre plage du même jour");
        }
    }

    private WorkingHours find(UUID businessId, UUID staffId, UUID id) {
        findStaff(businessId, staffId);
        return workingHours.findByIdAndStaffId(id, staffId)
                .orElseThrow(() -> new NotFoundException("Plage horaire introuvable : " + id));
    }

    private Staff findStaff(UUID businessId, UUID staffId) {
        return staffMembers.findByIdAndBusinessId(staffId, businessId)
                .orElseThrow(() -> new NotFoundException("Collaborateur introuvable : " + staffId));
    }
}
