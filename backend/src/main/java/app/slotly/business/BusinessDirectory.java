package app.slotly.business;

import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/**
 * Porte d'entrée publique du module business : les vérifications dont les autres modules
 * ont besoin, sans leur donner accès aux repositories.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BusinessDirectory {

    private final BusinessRepository businesses;
    private final StaffRepository staffMembers;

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
}
