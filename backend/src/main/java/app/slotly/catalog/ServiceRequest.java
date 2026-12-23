package app.slotly.catalog;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Données envoyées par le client pour créer ou modifier une prestation.
 * Les tampons, {@code active} et {@code staffIds} sont facultatifs : absents, ils gardent
 * leur valeur actuelle, ou la valeur par défaut de {@link Service} à la création.
 */
record ServiceRequest(
        @NotBlank @Size(max = 150) String name,
        String description,
        // Integer et non int : un champ absent vaut null, et @NotNull peut le signaler.
        @NotNull @Positive Integer durationMinutes,
        // Même format que NUMERIC(10,2) en base : 8 chiffres avant la virgule, 2 après.
        @NotNull @PositiveOrZero @Digits(integer = 8, fraction = 2) BigDecimal price,
        @PositiveOrZero Integer bufferBeforeMinutes,
        @PositiveOrZero Integer bufferAfterMinutes,
        Boolean active,
        // Liste vide = plus aucun collaborateur ; liste absente = inchangée.
        Set<@NotNull UUID> staffIds) {
}
