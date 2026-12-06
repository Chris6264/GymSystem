package com.epam.training.infrastructure.persistence.converter;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
class DurationConverterTest {
    private final DurationConverter converter=new DurationConverter();
    @Test void storesSeconds() { assertEquals(5400L,converter.convertToDatabaseColumn(Duration.ofMinutes(90))); }
    @Test void restoresDuration() { assertEquals(Duration.ofMinutes(90),converter.convertToEntityAttribute(5400L)); }
    @Test void preservesNull() { assertNull(converter.convertToDatabaseColumn(null)); assertNull(converter.convertToEntityAttribute(null)); }
    @Test void rejectsFractionalSeconds() { assertThrows(IllegalArgumentException.class,()->converter.convertToDatabaseColumn(Duration.ofMillis(1500))); }
}
