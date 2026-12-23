package hexlet.code;

import hexlet.code.database.Database;
import io.javalin.testtools.JavalinTest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppTest {
    @Test
    void rootRouteReturnsHelloWorld() {
        String jdbcUrl = "jdbc:h2:mem:app-test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        Database database = Database.create(jdbcUrl);
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            var response = client.get("/");
            assertEquals(200, response.code());
            assertEquals("Hello World", response.body().string());
        });
    }

    @Test
    void portConfigurationUsesDefaultAndRejectsInvalidValues() {
        assertEquals(7070, App.resolvePort(null));
        assertEquals(8080, App.resolvePort("8080"));
        assertThrows(IllegalArgumentException.class, () -> App.resolvePort("not-a-port"));
        assertThrows(IllegalArgumentException.class, () -> App.resolvePort("65536"));
    }
}