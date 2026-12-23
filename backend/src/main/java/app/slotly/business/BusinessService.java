package app.slotly.business;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import app.slotly.shared.ConflictException;
import app.slotly.shared.NotFoundException;
import lombok.RequiredArgsConstructor;

/** Règles métier de l'établissement. Lecture seule par défaut ; les écritures ouvrent leur transaction. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
class BusinessService {

    private final BusinessRepository businesses;

    List<BusinessResponse> list() {
        return businesses.findAll(Sort.by("name")).stream().map(BusinessResponse::from).toList();
    }

    BusinessResponse get(UUID id) {
        return BusinessResponse.from(find(id));
    }

    @Transactional
    BusinessResponse create(BusinessRequest request) {
        if (businesses.existsBySlug(request.slug())) {
            throw slugTaken(request.slug());
        }
        Business business = new Business(request.name(), request.slug());
        apply(request, business);
        // flush : le SQL part tout de suite, donc les dates générées sont dans la réponse.
        return BusinessResponse.from(businesses.saveAndFlush(business));
    }

    @Transactional
    BusinessResponse update(UUID id, BusinessRequest request) {
        Business business = find(id);
        if (businesses.existsBySlugAndIdNot(request.slug(), id)) {
            throw slugTaken(request.slug());
        }
        apply(request, business);
        return BusinessResponse.from(businesses.saveAndFlush(business));
    }

    /** Supprime aussi tout ce qui dépend de l'établissement (ON DELETE CASCADE dans V1). */
    @Transactional
    void delete(UUID id) {
        businesses.delete(find(id));
    }

    private Business find(UUID id) {
        return businesses.findById(id)
                .orElseThrow(() -> new NotFoundException("Établissement introuvable : " + id));
    }

    private static void apply(BusinessRequest request, Business business) {
        business.setName(request.name());
        business.setSlug(request.slug());
        business.setAddress(request.address());
        business.setPhone(request.phone());
        business.setLogoUrl(request.logoUrl());
        business.setDescription(request.description());
        business.setCategory(request.category());
        if (request.timeZone() != null) {
            business.setTimeZone(request.timeZone());
        }
        if (request.minBookingNoticeMinutes() != null) {
            business.setMinBookingNoticeMinutes(request.minBookingNoticeMinutes());
        }
        if (request.maxBookingHorizonDays() != null) {
            business.setMaxBookingHorizonDays(request.maxBookingHorizonDays());
        }
        if (request.slotStepMinutes() != null) {
            business.setSlotStepMinutes(request.slotStepMinutes());
        }
        if (request.manualConfirmation() != null) {
            business.setManualConfirmation(request.manualConfirmation());
        }
    }

    private static ConflictException slugTaken(String slug) {
        return new ConflictException("Le slug « " + slug + " » est déjà utilisé");
    }
}
