package app.slotly.catalog;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Porte d'entrée publique du module catalog, comme BusinessDirectory pour le module business. */
@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceDirectory {

    private final ServiceRepository services;

    /**
     * La prestation, si ce collaborateur peut la réaliser.
     * Répond 404 si elle n'existe pas, 409 si elle est archivée ou si le collaborateur ne la fait pas.
     */
    public Service getBookableService(UUID businessId, UUID serviceId, UUID staffId) {
        Service service = services.findByIdAndBusinessId(serviceId, businessId)
                .orElseThrow(() -> new NotFoundException("Prestation introuvable : " + serviceId));
        if (!service.isActive()) {
            throw new ConflictException("Cette prestation est archivée");
        }
        if (!service.getStaffIds().contains(staffId)) {
            throw new ConflictException("Ce collaborateur ne réalise pas cette prestation");
        }
        return service;
    }

    /** Les prestations demandées, même archivées. */
    public List<Service> getServices(Collection<UUID> serviceIds) {
        return services.findAllById(serviceIds);
    }
}
