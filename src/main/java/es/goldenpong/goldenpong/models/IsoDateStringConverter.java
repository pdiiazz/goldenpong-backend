package es.goldenpong.goldenpong.models;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalDate;

@Converter
public class IsoDateStringConverter implements AttributeConverter<String, LocalDate> {

    @Override
    public LocalDate convertToDatabaseColumn(String attribute) {
        return attribute == null ? null : LocalDate.parse(attribute);
    }

    @Override
    public String convertToEntityAttribute(LocalDate dbData) {
        return dbData == null ? null : dbData.toString();
    }
}
