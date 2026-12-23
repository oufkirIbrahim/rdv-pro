package app.slotly.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TimeRangeTests {

    /** Chaque ligne est comparée à un rendez-vous de 10h00 à 10h30. */
    @ParameterizedTest(name = "{0}-{1} : {3}")
    @CsvSource({
            "09:00, 09:30, false, bien avant",
            "09:30, 10:00, false, finit quand le rendez-vous commence",
            "09:45, 10:15, true,  déborde sur le début",
            "10:00, 10:30, true,  exactement la même période",
            "10:10, 10:20, true,  à l'intérieur",
            "09:00, 12:00, true,  englobe le rendez-vous",
            "10:15, 10:45, true,  déborde sur la fin",
            "10:30, 11:00, false, commence quand le rendez-vous finit",
            "11:00, 11:30, false, bien après",
    })
    void chevauchement(String start, String end, boolean expected, String cas) {
        TimeRange appointment = range("10:00", "10:30");
        TimeRange slot = range(start, end);

        assertThat(slot.overlaps(appointment)).isEqualTo(expected);
        assertThat(appointment.overlaps(slot)).as("même réponse dans l'autre sens").isEqualTo(expected);
    }

    private static TimeRange range(String start, String end) {
        return new TimeRange(at(start), at(end));
    }

    private static Instant at(String time) {
        return Instant.parse("2027-01-04T" + time + ":00Z");
    }
}
