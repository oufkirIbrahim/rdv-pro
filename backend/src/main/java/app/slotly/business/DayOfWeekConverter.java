package app.slotly.business;

import java.time.DayOfWeek;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * {@link DayOfWeek} &lt;-&gt; SMALLINT ISO 8601 (1 = lundi ... 7 = dimanche).
 * Sans ce convertisseur, Hibernate stockerait l'ordinal (0 = lundi) ou le nom.
 */
@Converter
class DayOfWeekConverter implements AttributeConverter<DayOfWeek, Short> {

    @Override
    public Short convertToDatabaseColumn(DayOfWeek day) {
        return day == null ? null : (short) day.getValue();
    }

    @Override
    public DayOfWeek convertToEntityAttribute(Short value) {
        return value == null ? null : DayOfWeek.of(value);
    }
}
