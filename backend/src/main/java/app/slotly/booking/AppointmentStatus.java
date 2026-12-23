package app.slotly.booking;

import java.util.Arrays;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Statut d'un rendez-vous. Stocké en minuscules en base (voir ck_appointment_status).
 */
public enum AppointmentStatus {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    CANCELLED("cancelled"),
    COMPLETED("completed"),
    NO_SHOW("no_show");

    private final String code;

    AppointmentStatus(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Un RDV actif occupe le créneau (même règle que ex_appointment_no_overlap). */
    public boolean blocksSlot() {
        return this == PENDING || this == CONFIRMED;
    }

    public static AppointmentStatus fromCode(String code) {
        return Arrays.stream(values())
                .filter(s -> s.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Statut inconnu : " + code));
    }

    @Converter
    public static class DbConverter implements AttributeConverter<AppointmentStatus, String> {

        @Override
        public String convertToDatabaseColumn(AppointmentStatus status) {
            return status == null ? null : status.code;
        }

        @Override
        public AppointmentStatus convertToEntityAttribute(String value) {
            return value == null ? null : fromCode(value);
        }
    }
}
