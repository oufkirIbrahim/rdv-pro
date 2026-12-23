package app.slotly.booking;

import java.util.Arrays;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Origine d'un rendez-vous. Stockée en minuscules en base (voir ck_appointment_source).
 */
public enum AppointmentSource {
    ONLINE("online"),
    MANUAL("manual");

    private final String code;

    AppointmentSource(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static AppointmentSource fromCode(String code) {
        return Arrays.stream(values())
                .filter(s -> s.code.equals(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Source inconnue : " + code));
    }

    @Converter
    public static class DbConverter implements AttributeConverter<AppointmentSource, String> {

        @Override
        public String convertToDatabaseColumn(AppointmentSource source) {
            return source == null ? null : source.code;
        }

        @Override
        public AppointmentSource convertToEntityAttribute(String value) {
            return value == null ? null : fromCode(value);
        }
    }
}
