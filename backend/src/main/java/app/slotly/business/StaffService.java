package app.slotly.business;

import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Règles métier des collaborateurs, toujours dans le cadre d'un établissement. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class StaffService {

    private final StaffRepository staffMembers;
    private final BusinessRepository businesses;

    List<StaffResponse> list(UUID businessId) {
        findBusiness(businessId);
        return staffMembers.findByBusinessIdOrderByDisplayName(businessId).stream()
                .map(StaffResponse::from)
                .toList();
    }

    StaffResponse get(UUID businessId, UUID staffId) {
        return StaffResponse.from(find(businessId, staffId));
    }

    @Transactional
    StaffResponse create(UUID businessId, StaffRequest request) {
        Staff staff = new Staff(findBusiness(businessId), request.displayName());
        apply(request, staff);
        return StaffResponse.from(staffMembers.saveAndFlush(staff));
    }

    @Transactional
    StaffResponse update(UUID businessId, UUID staffId, StaffRequest request) {
        Staff staff = find(businessId, staffId);
        apply(request, staff);
        return StaffResponse.from(staffMembers.saveAndFlush(staff));
    }

    @Transactional
    void delete(UUID businessId, UUID staffId) {
        Staff staff = find(businessId, staffId);
        try {
            staffMembers.delete(staff);
            // flush : force le DELETE maintenant, pour attraper ici un refus de PostgreSQL.
            staffMembers.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException(
                    "Ce collaborateur a des rendez-vous : désactivez-le (active = false) au lieu de le supprimer");
        }
    }

    private Staff find(UUID businessId, UUID staffId) {
        return staffMembers.findByIdAndBusinessId(staffId, businessId)
                .orElseThrow(() -> new NotFoundException("Collaborateur introuvable : " + staffId));
    }

    private Business findBusiness(UUID businessId) {
        return businesses.findById(businessId)
                .orElseThrow(() -> new NotFoundException("Établissement introuvable : " + businessId));
    }

    private static void apply(StaffRequest request, Staff staff) {
        staff.setDisplayName(request.displayName());
        if (request.color() != null) {
            staff.setColor(request.color());
        }
        if (request.active() != null) {
            staff.setActive(request.active());
        }
    }
}
