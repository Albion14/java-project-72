package hexlet.code;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hexlet.code.controller.UrlController;
import hexlet.code.database.Database;
import hexlet.code.model.Url;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import io.javalin.Javalin;
import io.javalin.testtools.HttpClient;
import io.javalin.testtools.JavalinTest;
import io.javalin.testtools.Response;
import io.javalin.testtools.TestConfig;
import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AppTest {
    private Database database;

    private Javalin app;

    private UrlRepository urlRepository;

    private UrlCheckRepository urlCheckRepository;

    private MockWebServer mockWebServer;

    private TestConfig testConfig;

    @BeforeEach
    void setUp() throws IOException {
        database = createDatabase();
        app = App.getApp(0, database);
        urlRepository = new UrlRepository(database.getDataSource());
        urlCheckRepository = new UrlCheckRepository(database.getDataSource());
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        testConfig = followRedirectsConfig();
    }

    @AfterEach
    void tearDown() {
        try {
            if (app != null) {
                app.stop();
            }
        } finally {
            try {
                if (database != null) {
                    database.close();
                }
            } finally {
                if (mockWebServer != null) {
                    try {
                        mockWebServer.shutdown();
                    } catch (IOException exception) {
                        throw new IllegalStateException(
                                "Could not stop mock web server", exception);
                    }
                }
            }
        }
    }

    @Test
    void rootRouteRendersHomePage() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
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
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = postUrl(client, "https://hexlet.io");
                    assertEquals(200, response.code());
                    String body = response.body().string();
                    assertTrue(body.contains("data-test=\"url\""));
                    assertTrue(body.contains("https://hexlet.io"));
                    assertTrue(urlRepository.findByName("https://hexlet.io").isPresent());
                    assertTrue(body.contains("Страница успешно добавлена"));
                    assertFalse(
                            client.get("/urls/1")
                                    .body()
                                    .string()
                                    .contains("Страница успешно добавлена"));
                });
    }

    @Test
    void normalizesPathAndQuery() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = postUrl(client, "https://hexlet.io/course?ref=home#top");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("data-test=\"url\""));
                    assertTrue(urlRepository.findByName("https://hexlet.io").isPresent());
                    assertFalse(urlRepository.findByName("https://hexlet.io/course").isPresent());
                });
    }

    @Test
    void keepsExplicitPort() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    postUrl(client, "https://hexlet.io:8443/path");
                    assertTrue(urlRepository.findByName("https://hexlet.io:8443").isPresent());
                });
    }

    @Test
    void rejectsEmptyPort() {
        assertInvalidUrls("https://hexlet.io:/path");
    }

    @Test
    void rejectsNonNumericPort() {
        assertInvalidUrls("https://hexlet.io:abc/path");
    }

    @Test
    void rejectsPortOutsideAllowedRange() {
        assertInvalidUrls("https://hexlet.io:65536/path", "https://hexlet.io:0/path");
    }

    @Test
    void removesUserInfoFromStoredUrl() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    postUrl(client, "https://hexlet-user:secret@hexlet.io/path");
                    Url storedUrl = urlRepository.findByName("https://hexlet.io").orElseThrow();
                    assertEquals("https://hexlet.io", storedUrl.name());
                });
    }

    @Test
    void rejectsUrlWithoutSchemeOrHost() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    assertEquals(422, postUrl(client, "hexlet.io/path").code());
                    assertEquals(422, postUrl(client, "https:///path").code());
                    assertTrue(urlRepository.findAll().isEmpty());
                });
    }

    @Test
    void onlyTreatsUniqueConstraintSqlStateAsDuplicate() {
        assertTrue(
                UrlController.isUniqueConstraintViolation(new SQLException("duplicate", "23505")));
        assertFalse(
                UrlController.isUniqueConstraintViolation(
                        new SQLException("foreign key", "23503")));
        assertFalse(
                UrlController.isUniqueConstraintViolation(
                        new SQLException("database unavailable", "08006")));
    }

    @Test
    void invalidUrlRendersHomePageWith422() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = postUrl(client, "not a url");
                    assertEquals(422, response.code());
                    String body = response.body().string();
                    assertTrue(body.contains("Некорректный URL"));
                    assertTrue(body.contains("Анализатор страниц"));
                    assertTrue(urlRepository.findAll().isEmpty());
                });
    }

    @Test
    void duplicateUrlRedirectsToExistingRecord() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Url existing = urlRepository.save("https://hexlet.io");
                    Response response = postUrl(client, "https://hexlet.io/path");
                    assertEquals(200, response.code());
                    String body = response.body().string();
                    assertTrue(body.contains("data-test=\"url\""));
                    assertTrue(body.contains("https://hexlet.io"));
                    assertTrue(body.contains("Страница уже существует"));
                    assertFalse(body.contains("Страница успешно добавлена"));
                    assertEquals(1, urlRepository.findAll().size());
                    assertFalse(
                            client.get("/urls/" + existing.id())
                                    .body()
                                    .string()
                                    .contains("Страница уже существует"));
                });
    }

    @Test
    void postRedirectsToTheCreatedOrExistingUrlId() {
        JavalinTest.test(
                app,
                noRedirectsConfig(),
                (server, client) -> {
                    Response createdResponse = postUrl(client, "https://hexlet.io");
                    assertEquals(302, createdResponse.code());
                    assertEquals("/urls/1", createdResponse.headers().get("Location").get(0));

                    Response duplicateResponse = postUrl(client, "https://hexlet.io/path");
                    assertEquals(302, duplicateResponse.code());
                    assertEquals("/urls/1", duplicateResponse.headers().get("Location").get(0));
                    assertEquals(1, urlRepository.findAll().size());
                });
    }

    @Test
    void listsUrlsNewestFirstWithDetailsLinksAndFormattedDates() {
        urlRepository.save("https://old.example", LocalDateTime.parse("2024-01-02T10:00:00"));
        urlRepository.save("https://new.example", LocalDateTime.parse("2025-03-04T10:00:00"));

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    var response = client.get("/urls");
                    assertEquals(200, response.code());
                    String body = response.body().string();
                    assertTrue(body.contains("data-test=\"urls\""));
                    assertTrue(body.contains("href=\"/urls/1\""));
                    assertTrue(body.contains("href=\"/urls/2\""));
                    assertTrue(body.contains("2024-01-02"));
                    assertTrue(body.contains("2025-03-04"));
                    assertTrue(body.contains("—"));
                    assertTrue(
                            body.indexOf("https://new.example")
                                    < body.indexOf("https://old.example"));
                });
    }

    @Test
    void showsOneUrlWithFormattedDate() {
        Url url =
                urlRepository.save("https://hexlet.io", LocalDateTime.parse("2025-06-07T08:09:10"));

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    var response = client.get("/urls/" + url.id());
                    assertEquals(200, response.code());
                    String body = response.body().string();
                    assertTrue(body.contains("data-test=\"url\""));
                    assertTrue(body.contains("https://hexlet.io"));
                    assertTrue(body.contains("2025-06-07"));
                    assertTrue(body.contains("action=\"/urls/" + url.id() + "/checks\""));
                    assertTrue(body.contains("Запустить проверку"));
                    assertTrue(body.contains("data-test=\"checks\""));
                    assertFalse(body.contains("Последняя проверка"));
                });
    }

    @Test
    void missingUrlReturns404() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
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

    @Test
    void successfulCheckStoresExtractedPageDataAndShowsFlash() {
        mockWebServer.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                """
                <!doctype html><html><head><title>Example title</title>
                <meta name="description" content="Example description"></head>
                <body><h1>Example heading</h1></body></html>
                """));
        Url url = urlRepository.save(mockWebServer.url("/page?ignored=yes").toString());

        JavalinTest.test(
                app,
                noRedirectsConfig(),
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(302, response.code());
                    assertEquals("/urls/" + url.id(), response.headers().get("Location").get(0));

                    var checks = urlCheckRepository.findByUrlId(url.id());
                    assertEquals(1, checks.size());
                    assertEquals(200, checks.get(0).statusCode());
                    assertEquals("Example title", checks.get(0).title());
                    assertEquals("Example heading", checks.get(0).h1());
                    assertEquals("Example description", checks.get(0).description());

                    String body = client.get("/urls/" + url.id()).body().string();
                    assertTrue(body.contains("Страница успешно проверена"));
                    assertTrue(body.contains("data-test=\"checks\""));
                    assertTrue(body.contains("200"));

                    String listBody = client.get("/urls").body().string();
                    assertTrue(listBody.contains("200"));
                    assertTrue(listBody.contains("href=\"/urls/" + url.id() + "\""));
                    String refreshedDetailBody = client.get("/urls/" + url.id()).body().string();
                    assertFalse(refreshedDetailBody.contains("Страница успешно проверена"));
                });
    }

    @Test
    void followsHttpRedirectAndStoresFinalResponse() {
        mockWebServer.enqueue(
                new MockResponse().setResponseCode(302).setHeader("Location", "/final-page"));
        mockWebServer.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                """
                <html><head><title>Redirect destination</title>
                <meta name="description" content="After redirect"></head>
                <body><h1>Final heading</h1></body></html>
                """));
        Url url = urlRepository.save(mockWebServer.url("/start").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("Страница успешно проверена"));

                    var checks = urlCheckRepository.findByUrlId(url.id());
                    assertEquals(1, checks.size());
                    assertEquals(200, checks.get(0).statusCode());
                    assertEquals("Redirect destination", checks.get(0).title());
                    assertEquals("Final heading", checks.get(0).h1());
                    assertEquals("After redirect", checks.get(0).description());
                    assertEquals(2, mockWebServer.getRequestCount());
                });
    }

    @Test
    void extractsOnlyTheFirstH1() {
        mockWebServer.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody(
                                """
                <html><body><h1>First heading</h1><h1>Second heading</h1></body></html>
                """));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    var checks = urlCheckRepository.findByUrlId(url.id());
                    assertEquals(1, checks.size());
                    assertEquals("First heading", checks.get(0).h1());
                });
    }

    @Test
    void timeoutShowsErrorFlashAndDoesNotSaveCheck() {
        mockWebServer.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setHeadersDelay(6, TimeUnit.SECONDS)
                        .setBody("<html><title>Too late</title></html>"));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("Произошла ошибка при проверке"));
                    assertTrue(urlCheckRepository.findByUrlId(url.id()).isEmpty());
                });
    }

    @Test
    void listShowsEachUrlWithItsOwnLatestCheck() {
        Url firstUrl = urlRepository.save("https://first.example");
        Url secondUrl = urlRepository.save("https://second.example");
        urlCheckRepository.save(
                firstUrl.id(),
                200,
                "old first",
                "old",
                "old",
                LocalDateTime.parse("2025-01-01T10:00:00"));
        urlCheckRepository.save(
                firstUrl.id(),
                211,
                "latest first",
                "first",
                "first",
                LocalDateTime.parse("2025-03-01T10:00:00"));
        urlCheckRepository.save(
                secondUrl.id(),
                200,
                "old second",
                "old",
                "old",
                LocalDateTime.parse("2025-01-02T10:00:00"));
        urlCheckRepository.save(
                secondUrl.id(),
                222,
                "latest second",
                "second",
                "second",
                LocalDateTime.parse("2025-04-01T10:00:00"));

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    String body = client.get("/urls").body().string();
                    String firstRow = rowContaining(body, firstUrl.name());
                    String secondRow = rowContaining(body, secondUrl.name());
                    assertTrue(firstRow.contains("211"));
                    assertTrue(firstRow.contains("2025-03-01"));
                    assertFalse(firstRow.contains("222"));
                    assertTrue(secondRow.contains("222"));
                    assertTrue(secondRow.contains("2025-04-01"));
                    assertFalse(secondRow.contains("211"));
                });
    }

    @Test
    void unsuccessfulHttpResponseDoesNotCreateCheckAndShowsErrorFlash() {
        mockWebServer.enqueue(new MockResponse().setResponseCode(404).setBody("missing"));
        mockWebServer.enqueue(new MockResponse().setResponseCode(500).setBody("unavailable"));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response notFoundResponse = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, notFoundResponse.code());
                    assertTrue(
                            notFoundResponse
                                    .body()
                                    .string()
                                    .contains("Произошла ошибка при проверке"));
                    Response serverErrorResponse = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, serverErrorResponse.code());
                    assertTrue(
                            serverErrorResponse
                                    .body()
                                    .string()
                                    .contains("Произошла ошибка при проверке"));
                    assertTrue(urlCheckRepository.findByUrlId(url.id()).isEmpty());
                    assertEquals(2, mockWebServer.getRequestCount());
                    assertFalse(
                            client.get("/urls/" + url.id())
                                    .body()
                                    .string()
                                    .contains("Произошла ошибка при проверке"));
                });
    }

    @Test
    void networkFailureDoesNotCreateCheckAndShowsErrorFlash() {
        mockWebServer.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("Произошла ошибка при проверке"));
                    assertTrue(urlCheckRepository.findByUrlId(url.id()).isEmpty());
                });
    }

    @Test
    void missingHtmlFieldsAreStoredAsNull() {
        mockWebServer.enqueue(
                new MockResponse().setResponseCode(200).setBody("<html><body></body></html>"));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("Страница успешно проверена"));
                    var check = urlCheckRepository.findByUrlId(url.id()).get(0);
                    assertEquals(200, check.statusCode());
                    assertNull(check.title());
                    assertNull(check.h1());
                    assertNull(check.description());
                });
    }

    @Test
    void emptyTitleIsStoredAsEmptyString() {
        mockWebServer.enqueue(
                new MockResponse()
                        .setResponseCode(200)
                        .setBody("<html><head><title></title></head><body></body></html>"));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    var check = urlCheckRepository.findByUrlId(url.id()).get(0);
                    assertEquals("", check.title());
                    assertNull(check.h1());
                    assertNull(check.description());
                });
    }

    @Test
    void noContentResponseIsSavedWithMissingHtmlFieldsAsNull() {
        mockWebServer.enqueue(new MockResponse().setResponseCode(204));
        Url url = urlRepository.save(mockWebServer.url("/").toString());

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/" + url.id() + "/checks");
                    assertEquals(200, response.code());
                    assertTrue(response.body().string().contains("Страница успешно проверена"));

                    var checks = urlCheckRepository.findByUrlId(url.id());
                    assertEquals(1, checks.size());
                    assertEquals(204, checks.get(0).statusCode());
                    assertNull(checks.get(0).title());
                    assertNull(checks.get(0).h1());
                    assertNull(checks.get(0).description());
                });
    }

    @Test
    void rendersCheckColumnsInOrderAndTruncatesLongValuesOnlyInView() {
        Url url = urlRepository.save("https://history.example");
        String longValue = "x".repeat(201);
        urlCheckRepository.save(url.id(), 200, longValue, longValue, longValue);

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    String body = client.get("/urls/" + url.id()).body().string();
                    int tableStart = body.indexOf("data-test=\"checks\"");
                    int idColumn = body.indexOf(">ID<", tableStart);
                    int statusColumn = body.indexOf(">Код ответа<", tableStart);
                    int h1Column = body.indexOf(">h1<", tableStart);
                    int titleColumn = body.indexOf(">title<", tableStart);
                    int descriptionColumn = body.indexOf(">description<", tableStart);
                    int dateColumn = body.indexOf(">Дата создания<", tableStart);
                    assertTrue(tableStart >= 0);
                    assertTrue(idColumn < statusColumn);
                    assertTrue(statusColumn < h1Column);
                    assertTrue(h1Column < titleColumn);
                    assertTrue(titleColumn < descriptionColumn);
                    assertTrue(descriptionColumn < dateColumn);

                    String displayedValue = "x".repeat(200) + "...";
                    assertTrue(body.contains(displayedValue));
                    assertFalse(body.contains(longValue));
                    var storedCheck = urlCheckRepository.findByUrlId(url.id()).get(0);
                    assertEquals(201, storedCheck.h1().length());
                    assertEquals(201, storedCheck.title().length());
                    assertEquals(201, storedCheck.description().length());
                });
    }

    @Test
    void doesNotTruncateCheckValuesOf200CharactersOrLess() {
        Url url = urlRepository.save("https://history.example");
        String h1 = "h".repeat(199);
        String title = "t".repeat(200);
        String description = "description";
        urlCheckRepository.save(url.id(), 200, title, h1, description);

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    String body = client.get("/urls/" + url.id()).body().string();
                    assertTrue(body.contains(h1));
                    assertTrue(body.contains(title));
                    assertTrue(body.contains(description));
                    assertFalse(body.contains(h1 + "..."));
                    assertFalse(body.contains(title + "..."));
                    assertFalse(body.contains(description + "..."));
                });
    }

    @Test
    void checkRouteForUnknownUrlReturns404WithoutCallingExternalServer() {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    Response response = client.post("/urls/999/checks");
                    assertEquals(404, response.code());
                    assertEquals(0, mockWebServer.getRequestCount());
                    assertTrue(urlCheckRepository.findByUrlId(999).isEmpty());
                });
    }

    @Test
    void detailAndListUseNewestCheckWhenSeveralChecksExist() {
        Url url = urlRepository.save("https://history.example");
        urlCheckRepository.save(
                url.id(),
                200,
                "older",
                "old",
                "old description",
                LocalDateTime.parse("2025-01-01T10:00:00"));
        urlCheckRepository.save(
                url.id(),
                201,
                "newer",
                "new",
                "new description",
                LocalDateTime.parse("2025-02-02T10:00:00"));

        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    String detailBody = client.get("/urls/" + url.id()).body().string();
                    assertTrue(detailBody.indexOf("201") < detailBody.indexOf("200"));

                    String listBody = client.get("/urls").body().string();
                    assertTrue(listBody.contains("201"));
                    assertTrue(listBody.contains("2025-02-02"));
                    assertFalse(listBody.contains("2025-01-01"));
                });
    }

    private static Database createDatabase() {
        return Database.create("jdbc:h2:mem:app-test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
    }

    private static TestConfig followRedirectsConfig() {
        java.net.http.HttpClient httpClient =
                java.net.http.HttpClient.newBuilder()
                        .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                        .followRedirects(java.net.http.HttpClient.Redirect.NORMAL)
                        .build();
        return new TestConfig(true, true, httpClient);
    }

    private static TestConfig noRedirectsConfig() {
        java.net.http.HttpClient httpClient =
                java.net.http.HttpClient.newBuilder()
                        .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                        .followRedirects(java.net.http.HttpClient.Redirect.NEVER)
                        .build();
        return new TestConfig(true, true, httpClient);
    }

    private void assertInvalidUrls(String... values) {
        JavalinTest.test(
                app,
                testConfig,
                (server, client) -> {
                    for (String value : values) {
                        Response response = postUrl(client, value);
                        assertEquals(422, response.code());
                        assertTrue(response.body().string().contains("Некорректный URL"));
                    }
                });
    }

    private static Response postUrl(HttpClient client, String url) {
        String encodedUrl = URLEncoder.encode(url, StandardCharsets.UTF_8);
        return client.request(
                "/urls",
                builder -> {
                    builder.header("Content-Type", "application/x-www-form-urlencoded");
                    builder.post(
                            java.net.http.HttpRequest.BodyPublishers.ofString("url=" + encodedUrl));
                });
    }

    private static String rowContaining(String html, String value) {
        int valueIndex = html.indexOf(value);
        if (valueIndex < 0) {
            throw new AssertionError("Expected URL row to contain " + value);
        }
        int rowEnd = html.indexOf("</tr>", valueIndex);
        if (rowEnd < 0) {
            throw new AssertionError("Expected URL row to have a closing tr tag");
        }
        return html.substring(valueIndex, rowEnd);
    }
}
