package app.slotly.booking;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Les départs possibles d'une journée, ex. {@code "2026-12-28T09:00:00+01:00"} : l'heure locale de
 * l'établissement, suivie de son décalage avec UTC.
 */
record AvailabilityResponse(LocalDate date, String timeZone, List<OffsetDateTime> starts) {
}
