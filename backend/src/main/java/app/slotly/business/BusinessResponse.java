package app.slotly.business;

import java.time.Instant;
import java.util.UUID;

/** Données renvoyées au client : on n'expose jamais l'entité JPA directement. */
record BusinessResponse(
        UUID id,
        String name,
        String slug,
        String address,
        String phone,
        String logoUrl,
        String description,
        String category,
        String timeZone,
        int minBookingNoticeMinutes,
        int maxBookingHorizonDays,
        int slotStepMinutes,
        boolean manualConfirmation,
        Instant createdAt,
        Instant updatedAt) {

    static BusinessResponse from(Business business) {
        return new BusinessResponse(
                business.getId(),
                business.getName(),
                business.getSlug(),
                business.getAddress(),
                business.getPhone(),
                business.getLogoUrl(),
                business.getDescription(),
                business.getCategory(),
                business.getTimeZone(),
                business.getMinBookingNoticeMinutes(),
                business.getMaxBookingHorizonDays(),
                business.getSlotStepMinutes(),
                business.isManualConfirmation(),
                business.getCreatedAt(),
                business.getUpdatedAt());
    }
}
