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

/** API REST des collaborateurs d'un établissement. */
@RestController
@RequestMapping("/api/businesses/{businessId}/staff")
@RequiredArgsConstructor
class StaffController {

    private final StaffService staffService;

    @GetMapping
    List<StaffResponse> list(@PathVariable UUID businessId) {
        return staffService.list(businessId);
    }

    @GetMapping("/{staffId}")
    StaffResponse get(@PathVariable UUID businessId, @PathVariable UUID staffId) {
        return staffService.get(businessId, staffId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    StaffResponse create(@PathVariable UUID businessId, @Valid @RequestBody StaffRequest request) {
        return staffService.create(businessId, request);
    }

    @PutMapping("/{staffId}")
    StaffResponse update(@PathVariable UUID businessId, @PathVariable UUID staffId,
            @Valid @RequestBody StaffRequest request) {
        return staffService.update(businessId, staffId, request);
    }

    @DeleteMapping("/{staffId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID businessId, @PathVariable UUID staffId) {
        staffService.delete(businessId, staffId);
    }
}
