package app.slotly.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Test unitaire : ni Spring ni base de données.
 * Sauf indication contraire, le collaborateur travaille de 9h00 à 12h00 et le pas est de 15 min.
 */
class SlotCalculatorTests {

    static final TimeRange MORNING = range("09:00", "12:00");
    static final Duration STEP = Duration.ofMinutes(15);

    final SlotCalculator calculator = new SlotCalculator();

    @Test
    void journeeVide() {
        assertThat(starts(List.of(), 30)).containsExactly(
                "09:00", "09:15", "09:30", "09:45", "10:00", "10:15",
                "10:30", "10:45", "11:00", "11:15", "11:30");
    }

    @Test
    void rendezVousAuMilieu() {
        assertThat(starts(List.of(range("10:00", "10:30")), 30)).containsExactly(
                "09:00", "09:15", "09:30",
                "10:30", "10:45", "11:00", "11:15", "11:30");
    }

    @Test
    void plusieursRendezVousDansLeDesordre() {
        List<TimeRange> busy = List.of(range("11:00", "12:00"), range("09:00", "10:00"));

        assertThat(starts(busy, 30)).containsExactly("10:00", "10:15", "10:30");
    }

    @Test
    void rendezVousQuiFinitEntreDeuxDeparts() {
        // Libre dès 10h20, mais on garde les départs prévus : le prochain est 10h30.
        assertThat(starts(List.of(range("09:00", "10:20")), 60)).containsExactly(
                "10:30", "10:45", "11:00");
    }

    @Test
    void absenceCommenceeAvantLesHoraires() {
        assertThat(starts(List.of(range("08:00", "11:00")), 30)).containsExactly(
                "11:00", "11:15", "11:30");
    }

    @Test
    void absenceToutLaJournee() {
        assertThat(starts(List.of(range("00:00", "23:00")), 30)).isEmpty();
    }

    @Test
    void prestationQuiRemplitExactementLesHoraires() {
        assertThat(starts(List.of(), 180)).containsExactly("09:00");
    }

    @Test
    void prestationTropLongue() {
        assertThat(starts(List.of(), 181)).isEmpty();
    }

    @Test
    void tamponApres() {
        // 30 min + 10 min de nettoyage. 9h30 finirait à 10h10, et 11h30 à 12h10.
        assertThat(starts(List.of(range("10:00", "10:30")), 30, 0, 10, STEP)).containsExactly(
                "09:00", "09:15",
                "10:30", "10:45", "11:00", "11:15");
    }

    @Test
    void tamponAvant() {
        // 10 min de préparation. 9h00 commencerait à 8h50, et 10h30 à 10h20.
        assertThat(starts(List.of(range("10:00", "10:30")), 30, 10, 0, STEP)).containsExactly(
                "09:15", "09:30",
                "10:45", "11:00", "11:15", "11:30");
    }

    @Test
    void pasDe30Minutes() {
        assertThat(starts(List.of(), 60, 0, 0, Duration.ofMinutes(30))).containsExactly(
                "09:00", "09:30", "10:00", "10:30", "11:00");
    }

    // --- Petits outils pour écrire les heures en texte ("09:30") dans les tests ---

    private List<String> starts(List<TimeRange> busy, int minutes) {
        return starts(busy, minutes, 0, 0, STEP);
    }

    private List<String> starts(List<TimeRange> busy, int minutes, int before, int after, Duration step) {
        return calculator.availableStarts(MORNING, busy, Duration.ofMinutes(minutes),
                        Duration.ofMinutes(before), Duration.ofMinutes(after), step)
                .stream()
                .map(start -> start.atOffset(ZoneOffset.UTC).toLocalTime().toString())
                .toList();
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(at(start), at(end));
    }

    private static Instant at(String time) {
        return Instant.parse("2027-01-04T" + time + ":00Z");
    }
}
