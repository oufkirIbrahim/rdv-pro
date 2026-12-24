package app.slotly.business;

import java.time.DayOfWeek;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/**
 * Porte d'entrée publique du module business : les vérifications et les lectures dont les autres
 * modules ont besoin, sans leur donner accès aux repositories.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessDirectory {

    private final BusinessRepository businesses;
    private final StaffRepository staffMembers;
    private final WorkingHoursRepository workingHours;
    private final TimeOffRepository timeOff;

    /** Répond 404 si l'établissement n'existe pas. */
    public void requireBusiness(UUID businessId) {
        if (!businesses.existsById(businessId)) {
            throw new NotFoundException("Établissement introuvable : " + businessId);
        }
    }

    /** Répond 409 si un des collaborateurs n'existe pas dans cet établissement. */
    public void requireStaff(UUID businessId, Set<UUID> staffIds) {
        if (!staffIds.isEmpty() && staffMembers.countByIdInAndBusinessId(staffIds, businessId) != staffIds.size()) {
            throw new ConflictException("Au moins un collaborateur ne fait pas partie de cet établissement");
        }
    }

    /** Répond 404 si l'établissement n'existe pas. */
    public Business getBusiness(UUID businessId) {
        return businesses.findById(businessId)
                .orElseThrow(() -> new NotFoundException("Établissement introuvable : " + businessId));
    }

    /** Répond 404 si le collaborateur n'existe pas dans cet établissement. */
    public Staff getStaff(UUID businessId, UUID staffId) {
        return staffMembers.findByIdAndBusinessId(staffId, businessId)
                .orElseThrow(() -> new NotFoundException("Collaborateur introuvable : " + staffId));
    }

    public List<WorkingHours> getWorkingHours(UUID staffId, DayOfWeek dayOfWeek) {
        return workingHours.findByStaffIdAndDayOfWeek(staffId, dayOfWeek);
    }

    /** Les absences qui touchent la période, même en partie. */
    public List<TimeOff> getTimeOff(UUID staffId, Instant from, Instant to) {
        return timeOff.findByStaffIdAndStartAtBeforeAndEndAtAfter(staffId, to, from);
    }
}
