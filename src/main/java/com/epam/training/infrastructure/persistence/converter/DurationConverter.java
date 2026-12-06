package com.epam.training.infrastructure.persistence.converter;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Duration;

@Converter
public class DurationConverter implements AttributeConverter<Duration, Long> {

    @Override
    public Long convertToDatabaseColumn(Duration duration) {
        if (duration == null) return null;

        if (duration.getNano() != 0) throw new IllegalArgumentException("Training duration must use whole seconds");

        return duration.getSeconds();
    }

    @Override
    public Duration convertToEntityAttribute(Long seconds) {
        return seconds == null
                ? null
                : Duration.ofSeconds(seconds);
    }
}