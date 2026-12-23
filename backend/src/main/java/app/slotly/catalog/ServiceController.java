package app.slotly.catalog;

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

/** API REST des prestations d'un établissement. */
@RestController
@RequestMapping("/api/businesses/{businessId}/services")
@RequiredArgsConstructor
class ServiceController {

    private final CatalogService catalogService;

    @GetMapping
    List<ServiceResponse> list(@PathVariable UUID businessId) {
        return catalogService.list(businessId);
    }

    @GetMapping("/{serviceId}")
    ServiceResponse get(@PathVariable UUID businessId, @PathVariable UUID serviceId) {
        return catalogService.get(businessId, serviceId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ServiceResponse create(@PathVariable UUID businessId, @Valid @RequestBody ServiceRequest request) {
        return catalogService.create(businessId, request);
    }

    @PutMapping("/{serviceId}")
    ServiceResponse update(@PathVariable UUID businessId, @PathVariable UUID serviceId,
            @Valid @RequestBody ServiceRequest request) {
        return catalogService.update(businessId, serviceId, request);
    }

    /** DELETE archive la prestation ; un PUT avec {@code "active": true} la réactive. */
    @DeleteMapping("/{serviceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable UUID businessId, @PathVariable UUID serviceId) {
        catalogService.archive(businessId, serviceId);
    }
}
