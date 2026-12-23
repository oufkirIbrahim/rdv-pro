package app.slotly.booking;

import java.time.Instant;

/**
 * Une période : début inclus, fin exclue. Sert pour les horaires, les rendez-vous et les absences.
 */
record TimeRange(Instant start, Instant end) {

    TimeRange {
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("Le début doit être avant la fin");
        }
    }

    /**
     * Vrai si les deux périodes ont au moins un moment en commun.
     * Deux périodes qui se suivent (10h00-10h30 puis 10h30-11h00) ne se chevauchent pas.
     */
    boolean overlaps(TimeRange other) {
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }
}
