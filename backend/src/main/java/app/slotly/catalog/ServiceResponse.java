package app.slotly.catalog;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Données renvoyées au client : on n'expose jamais l'entité JPA directement. */
record ServiceResponse(
        UUID id,
        UUID businessId,
        String name,
        String description,
        int durationMinutes,
        BigDecimal price,
        int bufferBeforeMinutes,
        int bufferAfterMinutes,
        boolean active,
        Set<UUID> staffIds,
        Instant createdAt,
        Instant updatedAt) {

    /** À appeler dans une méthode {@code @Transactional} : {@code staffIds} est chargé à la demande. */
    static ServiceResponse from(Service service) {
        return new ServiceResponse(
                service.getId(),
                service.getBusinessId(),
                service.getName(),
                service.getDescription(),
                service.getDurationMinutes(),
                service.getPrice(),
                service.getBufferBeforeMinutes(),
                service.getBufferAfterMinutes(),
                service.isActive(),
                // Copie : la réponse ne dépend plus de la collection gérée par Hibernate.
                Set.copyOf(service.getStaffIds()),
                service.getCreatedAt(),
                service.getUpdatedAt());
    }
}
