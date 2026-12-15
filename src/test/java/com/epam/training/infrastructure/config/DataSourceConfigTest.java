package com.epam.training.infrastructure.config;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class DataSourceConfigTest {
    @ParameterizedTest @ValueSource(strings={"DB_NAME","DB_USER","DB_PASSWORD"})
    void missingRequiredVariableFailsBeforeOpeningConnection(String missing) {
        var dotenv=mock(Dotenv.class, invocation->{
            if(invocation.getMethod().getName().equals("get")) {
                String key=invocation.getArgument(0); if(invocation.getArguments().length==2) return invocation.getArgument(1);
                if(key.equals(missing)) return " ";
                return switch(key) {case "DB_NAME"->"gym_system_test"; case "DB_USER"->"test_user"; case "DB_PASSWORD"->"test_password"; default->null;};
            }
            return RETURNS_DEFAULTS.answer(invocation);
        });
        var failure=assertThrows(IllegalStateException.class,()->new DataSourceConfig().dataSource(dotenv)); assertTrue(failure.getMessage().contains(missing));
    }
}
