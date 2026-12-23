package app.slotly.business;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** {@code color} et {@code active} sont facultatifs : absents, ils gardent leur valeur actuelle ou par défaut. */
record StaffRequest(
        @NotBlank @Size(max = 100) String displayName,
        @Pattern(regexp = "#[0-9A-Fa-f]{6}") String color,
        Boolean active) {
}
