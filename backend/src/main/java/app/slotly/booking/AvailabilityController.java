package app.slotly.booking;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** API REST des créneaux libres. */
@RestController
@RequestMapping("/api/businesses/{businessId}/availability")
@RequiredArgsConstructor
class AvailabilityController {

    private final AvailabilityService availabilityService;

    /** @param date au format 2026-12-28, dans le fuseau de l'établissement */
    @GetMapping
    AvailabilityResponse find(@PathVariable UUID businessId, @RequestParam UUID serviceId, @RequestParam UUID staffId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availabilityService.find(businessId, serviceId, staffId, date);
    }
}
