package hexlet.code;

import hexlet.code.database.Database;
import hexlet.code.model.Url;
import hexlet.code.repository.UrlRepository;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.rendering.template.JavalinJte;
import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.resolve.DirectoryCodeResolver;
import gg.jte.resolve.ResourceCodeResolver;

import java.nio.file.Files;
import java.nio.file.Path;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class App {
    private static final int DEFAULT_PORT = 7070;
    private static final Logger LOGGER = LoggerFactory.getLogger(App.class);

    static String getMode() {
        return isDevelopment() ? "development" : "production";
    }

    static boolean isDevelopment() {
        return "development".equalsIgnoreCase(System.getenv("APP_ENV"))
                && Files.isDirectory(Path.of("src/main/resources/templates"));
    }

    private static TemplateEngine createTemplateEngine(String mode) {
        if ("development".equals(mode)) {
            Path templateDirectory = Path.of("src/main/resources/templates");
            return TemplateEngine.create(new DirectoryCodeResolver(templateDirectory), Path.of("jte-classes"), ContentType.Html);
        }
        return TemplateEngine.create(new ResourceCodeResolver("templates", App.class.getClassLoader()), ContentType.Html);
    }

    public static Javalin getApp() {
        return getApp(resolvePort(System.getenv("PORT")), Database.create());
    }

    static Javalin getApp(int port) {
        return getApp(port, Database.create());
    }

    static Javalin getApp(int port, Database database) {
        try {
            database.initializeSchema();
            UrlRepository urlRepository = new UrlRepository(database.getDataSource());
            return Javalin.create(config -> {
                config.jetty.port = port;
                config.bundledPlugins.enableDevLogging();
                String mode = getMode();
                boolean development = "development".equals(mode);
                LOGGER.info("Starting in {} mode", mode);
                config.fileRenderer(new JavalinJte(createTemplateEngine(mode)));
                config.staticFiles.add(staticFiles -> {
                    staticFiles.hostedPath = "/";
                    staticFiles.directory = development ? "src/main/resources/static" : "/static";
                    staticFiles.location = development ? Location.EXTERNAL : Location.CLASSPATH;
                });
                config.routes.get("/", ctx -> {
                    Map<String, Object> model = new HashMap<>();
                    model.put("flashMessage", consumeFlashMessage(ctx));
                    ctx.render("index.jte", model);
                });
                config.routes.post("/urls", ctx -> {
                    String normalizedUrl;
                    try {
                        normalizedUrl = normalizeUrl(ctx.formParam("url"));
                    } catch (IllegalArgumentException exception) {
                        ctx.status(422).render("index.jte", Map.of("flashMessage", "Некорректный URL"));
                        return;
                    }

                    Optional<Url> existingUrl = urlRepository.findByName(normalizedUrl);
                    Url url;
                    String message;
                    if (existingUrl.isPresent()) {
                        url = existingUrl.get();
                        message = "Страница уже существует";
                    } else {
                        try {
                            url = urlRepository.save(normalizedUrl);
                            message = "Страница успешно добавлена";
                        } catch (IllegalStateException exception) {
                            if (!isUniqueConstraintViolation(exception)) {
                                throw exception;
                            }
                            url = urlRepository.findByName(normalizedUrl)
                                    .orElseThrow(() -> exception);
                            message = "Страница уже существует";
                        }
                    }
                    ctx.req().getSession(true).setAttribute("flashMessage", message);
                    ctx.redirect("/urls/" + url.id());
                });
                config.routes.get("/urls", ctx -> {
                    Map<String, Object> model = new HashMap<>();
                    model.put("urls", urlRepository.findAll());
                    model.put("flashMessage", consumeFlashMessage(ctx));
                    ctx.render("urls.jte", model);
                });
                config.routes.get("/urls/{id}", ctx -> {
                    long id;
                    try {
                        id = Long.parseLong(ctx.pathParam("id"));
                    } catch (NumberFormatException exception) {
                        ctx.status(404).result("Not Found");
                        return;
                    }
                    Optional<Url> url = urlRepository.findById(id);
                    if (url.isEmpty()) {
                        ctx.status(404).result("Not Found");
                        return;
                    }
                    Map<String, Object> model = new HashMap<>();
                    model.put("url", url.get());
                    model.put("flashMessage", consumeFlashMessage(ctx));
                    ctx.render("url.jte", model);
                });
                config.events.serverStopped(database::close);
                config.events.serverStartFailed(database::close);
            });
        } catch (RuntimeException exception) {
            database.close();
            throw exception;
        }
    }

    private static String normalizeUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("URL is empty");
        }
        try {
            URI uri = new URI(value.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (scheme == null || scheme.isBlank() || host == null || host.isBlank()) {
                throw new IllegalArgumentException("URL must have a scheme and host");
            }
            validatePort(uri);
            URL url = uri.toURL();
            String protocol = url.getProtocol();
            String normalized = protocol.toLowerCase(Locale.ROOT) + "://" + host.toLowerCase(Locale.ROOT);
            return url.getPort() < 0 ? normalized : normalized + ":" + url.getPort();
        } catch (URISyntaxException | MalformedURLException exception) {
            throw new IllegalArgumentException("Invalid URL", exception);
        }
    }

    private static void validatePort(URI uri) {
        String authority = uri.getRawAuthority();
        String server = authority.substring(authority.lastIndexOf('@') + 1);
        String portValue = null;

        if (server.startsWith("[")) {
            int closingBracket = server.indexOf(']');
            if (closingBracket < 0) {
                throw new IllegalArgumentException("Invalid URL host");
            }
            String suffix = server.substring(closingBracket + 1);
            if (!suffix.isEmpty()) {
                if (!suffix.startsWith(":")) {
                    throw new IllegalArgumentException("Invalid URL port");
                }
                portValue = suffix.substring(1);
            }
        } else {
            int colon = server.lastIndexOf(':');
            if (colon >= 0) {
                if (server.indexOf(':') != colon) {
                    throw new IllegalArgumentException("IPv6 hosts must be enclosed in brackets");
                }
                portValue = server.substring(colon + 1);
            }
        }

        if (portValue == null) {
            return;
        }
        if (portValue.isEmpty() || !portValue.chars().allMatch(character -> character >= '0' && character <= '9')) {
            throw new IllegalArgumentException("URL port must be numeric");
        }
        try {
            int port = Integer.parseInt(portValue);
            if (port < 1 || port > 65535) {
                throw new IllegalArgumentException("URL port must be between 1 and 65535");
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("URL port must be between 1 and 65535", exception);
        }
    }

    static boolean isUniqueConstraintViolation(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                for (SQLException current = sqlException; current != null; current = current.getNextException()) {
                    if ("23505".equals(current.getSQLState())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static String consumeFlashMessage(io.javalin.http.Context ctx) {
        jakarta.servlet.http.HttpSession session = ctx.req().getSession(false);
        if (session == null) {
            return null;
        }
        Object flashMessage = session.getAttribute("flashMessage");
        session.removeAttribute("flashMessage");
        return flashMessage instanceof String message ? message : null;
    }

    static int resolvePort(String portValue) {
        if (portValue == null) {
            return DEFAULT_PORT;
        }

        final int port;
        try {
            port = Integer.parseInt(portValue.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("PORT must be an integer between 1 and 65535", exception);
        }

        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("PORT must be an integer between 1 and 65535");
        }
        return port;
    }

    public static void main(String[] args) {
        Javalin app = getApp();
        Runtime.getRuntime().addShutdownHook(new Thread(app::stop));
        app.start();
    }
}
