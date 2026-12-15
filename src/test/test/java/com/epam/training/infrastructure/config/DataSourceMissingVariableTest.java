package com.epam.training.infrastructure.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class DataSourceMissingVariableTest {
    @Test void blankDatabaseNameIsRejectedBeforeConnecting() {
        Dotenv dotenv = mock(Dotenv.class);
        when(dotenv.get("DB_NAME")).thenReturn(" ");
        var ex = assertThrows(IllegalStateException.class, () -> new DataSourceConfig().dataSource(dotenv));
        assertTrue(ex.getMessage().contains("DB_NAME"));
    }
}
