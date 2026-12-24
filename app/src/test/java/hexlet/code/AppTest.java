package hexlet.code;

import hexlet.code.database.Database;
import hexlet.code.model.Url;
import hexlet.code.repository.UrlRepository;
import io.javalin.testtools.HttpClient;
import io.javalin.testtools.JavalinTest;
import io.javalin.testtools.Response;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppTest {
    @Test
    void rootRouteRendersHomePage() {
        Database database = createDatabase();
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
    void addsValidUrlAndRedirectsToItsPage() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            Response response = postUrl(client, "https://hexlet.io");
            assertRedirectDestination(response, "/urls/1");
            assertTrue(new UrlRepository(database.getDataSource()).findByName("https://hexlet.io").isPresent());
            assertFlashShownOnce(client, response, "/urls/1", "Страница успешно добавлена");
        });
    }

    @Test
    void normalizesPathAndQuery() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            Response response = postUrl(client, "https://hexlet.io/course?ref=home#top");
            assertRedirectDestination(response, "/urls/1");
            assertTrue(new UrlRepository(database.getDataSource()).findByName("https://hexlet.io").isPresent());
            assertFalse(new UrlRepository(database.getDataSource()).findByName("https://hexlet.io/course").isPresent());
        });
    }

    @Test
    void keepsExplicitPort() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            postUrl(client, "https://hexlet.io:8443/path");
            assertTrue(new UrlRepository(database.getDataSource()).findByName("https://hexlet.io:8443").isPresent());
        });
    }

    @Test
    void rejectsEmptyPort() {
        assertInvalidUrl("https://hexlet.io:/path");
    }

    @Test
    void rejectsNonNumericPort() {
        assertInvalidUrl("https://hexlet.io:abc/path");
    }

    @Test
    void rejectsPortOutsideAllowedRange() {
        assertInvalidUrl("https://hexlet.io:65536/path");
        assertInvalidUrl("https://hexlet.io:0/path");
    }

    @Test
    void removesUserInfoFromStoredUrl() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            postUrl(client, "https://hexlet-user:secret@hexlet.io/path");
            Url storedUrl = new UrlRepository(database.getDataSource()).findByName("https://hexlet.io").orElseThrow();
            assertEquals("https://hexlet.io", storedUrl.name());
        });
    }

    @Test
    void rejectsUrlWithoutSchemeOrHost() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            assertEquals(422, postUrl(client, "hexlet.io/path").code());
            assertEquals(422, postUrl(client, "https:///path").code());
            assertTrue(new UrlRepository(database.getDataSource()).findAll().isEmpty());
        });
    }

    @Test
    void onlyTreatsUniqueConstraintSqlStateAsDuplicate() {
        assertTrue(App.isUniqueConstraintViolation(new SQLException("duplicate", "23505")));
        assertFalse(App.isUniqueConstraintViolation(new SQLException("foreign key", "23503")));
        assertFalse(App.isUniqueConstraintViolation(new SQLException("database unavailable", "08006")));
    }

    @Test
    void invalidUrlRendersHomePageWith422() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            Response response = postUrl(client, "not a url");
            assertEquals(422, response.code());
            String body = response.body().string();
            assertTrue(body.contains("Некорректный URL"));
            assertTrue(body.contains("Анализатор страниц"));
            assertTrue(new UrlRepository(database.getDataSource()).findAll().isEmpty());
        });
    }

    @Test
    void duplicateUrlRedirectsToExistingRecord() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            UrlRepository repository = new UrlRepository(database.getDataSource());
            Url existing = repository.save("https://hexlet.io");
            Response response = postUrl(client, "https://hexlet.io/path");
            assertRedirectDestination(response, "/urls/" + existing.id());
            assertEquals(1, repository.findAll().size());
            assertFlashShownOnce(client, response, "/urls/" + existing.id(), "Страница уже существует");
        });
    }

    @Test
    void listsUrlsNewestFirstWithDetailsLinksAndFormattedDates() {
        Database database = createDatabase();
        database.initializeSchema();
        UrlRepository repository = new UrlRepository(database.getDataSource());
        repository.save("https://old.example", Timestamp.valueOf("2024-01-02 10:00:00"));
        repository.save("https://new.example", Timestamp.valueOf("2025-03-04 10:00:00"));

        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            var response = client.get("/urls");
            assertEquals(200, response.code());
            String body = response.body().string();
            assertTrue(body.contains("data-test=\"urls\""));
            assertTrue(body.contains("href=\"/urls/1\""));
            assertTrue(body.contains("href=\"/urls/2\""));
            assertTrue(body.contains("2024-01-02"));
            assertTrue(body.contains("2025-03-04"));
            assertTrue(body.indexOf("https://new.example") < body.indexOf("https://old.example"));
        });
    }

    @Test
    void showsOneUrlWithFormattedDate() {
        Database database = createDatabase();
        database.initializeSchema();
        Url url = new UrlRepository(database.getDataSource()).save(
                "https://hexlet.io", Timestamp.valueOf("2025-06-07 08:09:10"));

        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            var response = client.get("/urls/" + url.id());
            assertEquals(200, response.code());
            String body = response.body().string();
            assertTrue(body.contains("data-test=\"url\""));
            assertTrue(body.contains("https://hexlet.io"));
            assertTrue(body.contains("2025-06-07"));
        });
    }

    @Test
    void missingUrlReturns404() {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            assertEquals(404, client.get("/urls/999").code());
        });
    }

    @Test
    void portConfigurationUsesDefaultAndRejectsInvalidValues() {
        assertEquals(7070, App.resolvePort(null));
        assertEquals(8080, App.resolvePort("8080"));
        assertThrows(IllegalArgumentException.class, () -> App.resolvePort("not-a-port"));
        assertThrows(IllegalArgumentException.class, () -> App.resolvePort("65536"));
    }

    private static Database createDatabase() {
        return Database.create("jdbc:h2:mem:app-test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    private static void assertInvalidUrl(String value) {
        Database database = createDatabase();
        JavalinTest.test(App.getApp(0, database), (server, client) -> {
            Response response = postUrl(client, value);
            assertEquals(422, response.code());
            assertTrue(response.body().string().contains("Некорректный URL"));
        });
    }

    private static Response postUrl(HttpClient client, String url) {
        String encodedUrl = URLEncoder.encode(url, StandardCharsets.UTF_8);
        return client.request("/urls", builder -> {
            builder.header("Content-Type", "application/x-www-form-urlencoded");
            builder.post(java.net.http.HttpRequest.BodyPublishers.ofString("url=" + encodedUrl));
        });
    }

    private static void assertRedirectDestination(Response response, String destination) {
        assertEquals(302, response.code());
        assertEquals(destination, response.headers().get("Location").get(0));
    }

    private static void assertFlashShownOnce(HttpClient client, Response redirectResponse,
                                             String destination, String message) {
        String cookie = redirectResponse.headers().get("Set-Cookie").get(0).split(";", 2)[0];
        Response destinationResponse = client.get(destination, builder -> builder.header("Cookie", cookie));
        assertEquals(200, destinationResponse.code());
        assertTrue(destinationResponse.body().string().contains(message));
        Response nextResponse = client.get(destination, builder -> builder.header("Cookie", cookie));
        assertFalse(nextResponse.body().string().contains(message));
    }
}
