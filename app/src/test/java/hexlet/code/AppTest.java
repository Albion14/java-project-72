package hexlet.code;

import hexlet.code.database.Database;
import io.javalin.testtools.JavalinTest;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @Test
    void rootRouteRendersHomePage() {
        String jdbcUrl = "jdbc:h2:mem:app-test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        Database database = Database.create(jdbcUrl);
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            var response = client.get("/");
            assertEquals(200, response.code());
            String body = response.body().string();
            assertTrue(body.contains("Анализатор страниц"));
            assertTrue(body.contains("Бесплатно проверяйте сайты на SEO пригодность"));
            assertTrue(body.contains("Url для проверки"));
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
