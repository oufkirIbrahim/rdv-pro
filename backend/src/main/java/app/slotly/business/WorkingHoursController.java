package app.slotly.business;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** API REST des plages de travail d'un collaborateur. */
@RestController
@RequestMapping("/api/businesses/{businessId}/staff/{staffId}/working-hours")
@RequiredArgsConstructor
class WorkingHoursController {

    private final WorkingHoursService workingHoursService;

    @GetMapping
    List<WorkingHoursResponse> list(@PathVariable UUID businessId, @PathVariable UUID staffId) {
        return workingHoursService.list(businessId, staffId);
    }

    @GetMapping("/{id}")
    WorkingHoursResponse get(@PathVariable UUID businessId, @PathVariable UUID staffId, @PathVariable UUID id) {
        return workingHoursService.get(businessId, staffId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WorkingHoursResponse create(@PathVariable UUID businessId, @PathVariable UUID staffId, @Valid @RequestBody WorkingHoursRequest request) {
        return workingHoursService.create(businessId, staffId, request);
    }

    @PutMapping("/{id}")
    WorkingHoursResponse update(@PathVariable UUID businessId, @PathVariable UUID staffId, @PathVariable UUID id,
            @Valid @RequestBody WorkingHoursRequest request) {
        return workingHoursService.update(businessId, staffId, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID businessId, @PathVariable UUID staffId, @PathVariable UUID id) {
        workingHoursService.delete(businessId, staffId, id);
    }
}
