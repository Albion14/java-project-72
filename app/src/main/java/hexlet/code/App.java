package hexlet.code;

import gg.jte.ContentType;
import gg.jte.TemplateEngine;
import gg.jte.resolve.DirectoryCodeResolver;
import gg.jte.resolve.ResourceCodeResolver;
import hexlet.code.controller.UrlController;
import hexlet.code.database.Database;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import hexlet.code.service.UrlCheckService;
import hexlet.code.service.UrlNormalizer;
import hexlet.code.service.UrlService;
import io.javalin.Javalin;
import io.javalin.http.staticfiles.Location;
import io.javalin.rendering.template.JavalinJte;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class App {
    private static final int DEFAULT_PORT = 7070;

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
            return TemplateEngine.create(
                    new DirectoryCodeResolver(templateDirectory),
                    Path.of("jte-classes"),
                    ContentType.Html);
        }
        return TemplateEngine.create(
                new ResourceCodeResolver("templates", App.class.getClassLoader()),
                ContentType.Html);
    }

    public static Javalin getApp() {
        return getApp(resolvePort(System.getenv("PORT")), Database.create());
    }

    static Javalin getApp(int port) {
        return getApp(port, Database.create());
    }

    static Javalin getApp(int port, Database database) {
        UrlCheckService urlCheckService = new UrlCheckService();
        try {
            database.initializeSchema();
            UrlRepository urlRepository = new UrlRepository(database.getDataSource());
            UrlCheckRepository urlCheckRepository =
                    new UrlCheckRepository(database.getDataSource());
            UrlService urlService = new UrlService(urlRepository, urlCheckRepository);
            UrlController urlController =
                    new UrlController(
                            urlRepository,
                            urlCheckRepository,
                            urlService,
                            urlCheckService,
                            new UrlNormalizer());
            return Javalin.create(
                    config -> {
                        config.jetty.port = port;
                        config.bundledPlugins.enableDevLogging();
                        String mode = getMode();
                        boolean development = "development".equals(mode);
                        log.info("Starting in {} mode", mode);
                        config.fileRenderer(new JavalinJte(createTemplateEngine(mode)));
                        config.staticFiles.add(
                                staticFiles -> {
                                    staticFiles.hostedPath = "/";
                                    staticFiles.directory =
                                            development ? "src/main/resources/static" : "/static";
                                    staticFiles.location =
                                            development ? Location.EXTERNAL : Location.CLASSPATH;
                                });
                        urlController.register(config);
                        config.events.serverStopped(database::close);
                        config.events.serverStopped(urlCheckService::close);
                        config.events.serverStartFailed(database::close);
                        config.events.serverStartFailed(urlCheckService::close);
                    });
        } catch (RuntimeException exception) {
            database.close();
            urlCheckService.close();
            throw exception;
        }
    }

    static int resolvePort(String portValue) {
        if (portValue == null) {
            return DEFAULT_PORT;
        }

        final int port;
        try {
            port = Integer.parseInt(portValue.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "PORT must be an integer between 1 and 65535", exception);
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
