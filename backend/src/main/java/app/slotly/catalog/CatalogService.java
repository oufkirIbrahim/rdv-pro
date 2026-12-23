package app.slotly.catalog;

import java.util.List;
import java.util.UUID;

import org.springframework.transaction.annotation.Transactional;

import app.slotly.business.BusinessDirectory;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Règles métier des prestations, toujours dans le cadre d'un établissement. */
// Nom complet : ici, "Service" tout court désigne notre entité.
@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class CatalogService {

    private final ServiceRepository services;
    private final BusinessDirectory businessDirectory;

    List<ServiceResponse> list(UUID businessId) {
        businessDirectory.requireBusiness(businessId);
        return services.findByBusinessIdOrderByName(businessId).stream()
                .map(ServiceResponse::from)
                .toList();
    }

    ServiceResponse get(UUID businessId, UUID serviceId) {
        return ServiceResponse.from(find(businessId, serviceId));
    }

    @Transactional
    ServiceResponse create(UUID businessId, ServiceRequest request) {
        businessDirectory.requireBusiness(businessId);
        Service service = new Service(businessId, request.name(), request.durationMinutes(), request.price());
        apply(request, service);
        return ServiceResponse.from(services.saveAndFlush(service));
    }

    @Transactional
    ServiceResponse update(UUID businessId, UUID serviceId, ServiceRequest request) {
        Service service = find(businessId, serviceId);
        apply(request, service);
        return ServiceResponse.from(services.saveAndFlush(service));
    }

    /** Archive au lieu de supprimer : les anciens rendez-vous gardent leur prestation. */
    @Transactional
    void archive(UUID businessId, UUID serviceId) {
        // Pas de save() : Hibernate enregistre la modification à la fin de la transaction.
        find(businessId, serviceId).setActive(false);
    }

    private Service find(UUID businessId, UUID serviceId) {
        return services.findByIdAndBusinessId(serviceId, businessId)
                .orElseThrow(() -> new NotFoundException("Prestation introuvable : " + serviceId));
    }

    private void apply(ServiceRequest request, Service service) {
        // Vérifié en premier : aucune modification si un collaborateur est refusé.
        if (request.staffIds() != null) {
            businessDirectory.requireStaff(service.getBusinessId(), request.staffIds());
            // On garde les liens encore valables, puis on ajoute les nouveaux.
            service.getStaffIds().retainAll(request.staffIds());
            service.getStaffIds().addAll(request.staffIds());
        }
        service.setName(request.name());
        service.setDescription(request.description());
        service.setDurationMinutes(request.durationMinutes());
        service.setPrice(request.price());
        if (request.bufferBeforeMinutes() != null) {
            service.setBufferBeforeMinutes(request.bufferBeforeMinutes());
        }
        if (request.bufferAfterMinutes() != null) {
            service.setBufferAfterMinutes(request.bufferAfterMinutes());
        }
        if (request.active() != null) {
            service.setActive(request.active());
        }
    }
}
