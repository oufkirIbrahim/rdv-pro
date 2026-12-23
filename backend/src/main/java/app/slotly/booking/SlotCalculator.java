package app.slotly.booking;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Calcule les heures de départ possibles pour une prestation.
 * <p>
 * Java pur : ni Spring, ni base de données. Tout ce dont l'algorithme a besoin arrive en paramètre.
 */
class SlotCalculator {

    /**
     * Règles :
     * <ul>
     * <li>on essaie un départ au début des horaires, puis un à chaque pas ;</li>
     * <li>la période à vérifier va de (départ - tampon avant) à (départ + durée + tampon après) ;</li>
     * <li>cette période doit tenir en entier dans les horaires, tampons compris ;</li>
     * <li>elle ne doit chevaucher aucune période occupée.</li>
     * </ul>
     *
     * @param workingHours une plage de travail (une journée avec pause déjeuner = deux appels)
     * @param busy         rendez-vous et absences, dans n'importe quel ordre
     * @param duration     durée de la prestation, sans les tampons
     * @param bufferBefore tampon avant la prestation, {@link Duration#ZERO} s'il n'y en a pas
     * @param bufferAfter  tampon après la prestation, {@link Duration#ZERO} s'il n'y en a pas
     * @param step         écart entre deux départs essayés, 15 min par défaut dans l'application
     * @return les heures de départ vues par le client (sans le tampon avant), de la plus tôt à la
     *         plus tard ; une liste vide si rien n'est possible
     */
    List<Instant> availableStarts(TimeRange workingHours, List<TimeRange> busy, Duration duration,
            Duration bufferBefore, Duration bufferAfter, Duration step) {
        List<Instant> starts = new ArrayList<>();
        Instant start = workingHours.start();

        while (!start.plus(duration).plus(bufferAfter).isAfter(workingHours.end())) {
            TimeRange occupied = new TimeRange(start.minus(bufferBefore), start.plus(duration).plus(bufferAfter));

            boolean startsTooEarly = occupied.start().isBefore(workingHours.start());
            boolean isFree = busy.stream().noneMatch(period -> period.overlaps(occupied));

            if (!startsTooEarly && isFree) {
                starts.add(start);
            }
            start = start.plus(step);
        }
        return starts;
    }
}
