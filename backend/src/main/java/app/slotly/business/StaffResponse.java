package app.slotly.business;

import java.time.Instant;
import java.util.UUID;

record StaffResponse(
        UUID id,
        UUID businessId,
        String displayName,
        String color,
        boolean active,
        Instant createdAt,
        Instant updatedAt) {

    static StaffResponse from(Staff staff) {
        return new StaffResponse(
                staff.getId(),
                staff.getBusiness().getId(),
                staff.getDisplayName(),
                staff.getColor(),
                staff.isActive(),
                staff.getCreatedAt(),
                staff.getUpdatedAt());
    }
}
