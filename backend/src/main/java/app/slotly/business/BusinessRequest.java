package app.slotly.business;

import java.time.ZoneId;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Données envoyées par le client pour créer ou modifier un établissement.
 * Les paramètres (fuseau, délais, validation manuelle) sont facultatifs : absents, ils gardent
 * leur valeur actuelle, ou la valeur par défaut de {@link Business} à la création.
 */
record BusinessRequest(
        @NotBlank @Size(max = 150) String name,
        // Même règle que ck_business_slug_format en base : minuscules, chiffres et tirets.
        @NotBlank @Size(max = 100) @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*") String slug,
        @Size(max = 255) String address,
        @Size(max = 30) String phone,
        @Size(max = 500) @Pattern(regexp = "https?://.+") String logoUrl,
        String description,
        @Size(max = 50) String category,
        @Size(max = 50) String timeZone,
        @PositiveOrZero Integer minBookingNoticeMinutes,
        @Positive Integer maxBookingHorizonDays,
        @Positive Integer slotStepMinutes,
        Boolean manualConfirmation) {

    @AssertTrue(message = "doit être un fuseau horaire IANA, ex. Europe/Paris")
    boolean isTimeZoneValid() {
        return timeZone == null || ZoneId.getAvailableZoneIds().contains(timeZone);
    }
}
