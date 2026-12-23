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

/** API REST des établissements : traduit HTTP en appels au service, sans règle métier. */
@RestController
@RequestMapping("/api/businesses")
@RequiredArgsConstructor
class BusinessController {

    private final BusinessService businessService;

    @GetMapping
    List<BusinessResponse> list() {
        return businessService.list();
    }

    @GetMapping("/{id}")
    BusinessResponse get(@PathVariable UUID id) {
        return businessService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BusinessResponse create(@Valid @RequestBody BusinessRequest request) {
        return businessService.create(request);
    }

    @PutMapping("/{id}")
    BusinessResponse update(@PathVariable UUID id,
            @Valid @RequestBody BusinessRequest request) {
        return businessService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        businessService.delete(id);
    }
}
