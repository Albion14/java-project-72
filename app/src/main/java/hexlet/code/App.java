package hexlet.code;

import hexlet.code.database.Database;
import io.javalin.Javalin;

public class App {
    private static final int DEFAULT_PORT = 7070;

    public static Javalin getApp() {
        return getApp(resolvePort(System.getenv("PORT")), Database.create());
    }

    static Javalin getApp(int port) {
        return getApp(port, Database.create());
    }

    static Javalin getApp(int port, Database database) {
        return Javalin.create(config -> {
            config.jetty.port = port;
            config.bundledPlugins.enableDevLogging();
            config.routes.get("/", ctx -> ctx.result("Hello World"));
            config.events.serverStarting(database::initializeSchema);
            config.events.serverStopped(database::close);
            config.events.serverStartFailed(database::close);
        });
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