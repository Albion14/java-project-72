package hexlet.code.controller;

import hexlet.code.model.Url;
import hexlet.code.repository.UrlCheckRepository;
import hexlet.code.repository.UrlRepository;
import hexlet.code.service.UrlCheckService;
import hexlet.code.service.UrlNormalizer;
import hexlet.code.service.UrlService;
import io.javalin.config.JavalinConfig;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import java.net.MalformedURLException;
import java.net.URISyntaxException;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class UrlController {
    private static final String FLASH_SESSION_KEY = "flashMessage";

    private final UrlRepository urlRepository;

    private final UrlCheckRepository urlCheckRepository;

    private final UrlService urlService;

    private final UrlCheckService urlCheckService;

    private final UrlNormalizer urlNormalizer;

    public UrlController(
            UrlRepository urlRepository,
            UrlCheckRepository urlCheckRepository,
            UrlService urlService,
            UrlCheckService urlCheckService,
            UrlNormalizer urlNormalizer) {
        this.urlRepository = urlRepository;
        this.urlCheckRepository = urlCheckRepository;
        this.urlService = urlService;
        this.urlCheckService = urlCheckService;
        this.urlNormalizer = urlNormalizer;
    }

    public void register(JavalinConfig config) {
        config.routes.get("/", this::index);
        config.routes.post("/urls", this::create);
        config.routes.get("/urls", this::list);
        config.routes.get("/urls/{id}", this::show);
        config.routes.post("/urls/{id}/checks", this::check);
    }

    private void index(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("flashMessage", consumeFlashMessage(ctx));
        ctx.render("index.jte", model);
    }

    private void create(Context ctx) {
        String name;
        try {
            name = urlNormalizer.normalize(ctx.formParam("url"));
        } catch (IllegalArgumentException | URISyntaxException | MalformedURLException exception) {
            ctx.status(HttpStatus.UNPROCESSABLE_CONTENT.getCode())
                    .render("index.jte", Map.of("flashMessage", "Некорректный URL"));
            return;
        }

        Url existingUrl = urlRepository.findByName(name).orElse(null);
        Url url;
        String message;
        if (existingUrl != null) {
            url = existingUrl;
            message = "Страница уже существует";
        } else {
            try {
                url = urlRepository.save(name);
                message = "Страница успешно добавлена";
            } catch (IllegalStateException exception) {
                if (!isUniqueConstraintViolation(exception)) {
                    throw exception;
                }
                url = urlRepository.findByName(name).orElseThrow(() -> exception);
                message = "Страница уже существует";
            }
        }
        setFlashMessage(ctx, message);
        ctx.redirect("/urls/" + url.id());
    }

    private void list(Context ctx) {
        Map<String, Object> model = new HashMap<>();
        model.put("urls", urlService.findAllWithLastCheck());
        model.put("flashMessage", consumeFlashMessage(ctx));
        ctx.render("urls.jte", model);
    }

    private void show(Context ctx) {
        Url url = findUrl(ctx).orElse(null);
        if (url == null) {
            ctx.status(HttpStatus.NOT_FOUND.getCode()).result("Not Found");
            return;
        }
        Map<String, Object> model = new HashMap<>();
        model.put("url", url);
        model.put("checks", urlCheckRepository.findByUrlId(url.id()));
        model.put("flashMessage", consumeFlashMessage(ctx));
        ctx.render("url.jte", model);
    }

    private void check(Context ctx) {
        Url url = findUrl(ctx).orElse(null);
        if (url == null) {
            ctx.status(HttpStatus.NOT_FOUND.getCode()).result("Not Found");
            return;
        }

        UrlCheckService.CheckResult result;
        try {
            result = urlCheckService.check(url.name());
        } catch (Exception exception) {
            setFlashMessage(ctx, "Произошла ошибка при проверке");
            ctx.redirect("/urls/" + url.id());
            return;
        }

        urlCheckRepository.save(
                url.id(), result.statusCode(), result.title(), result.h1(), result.description());
        setFlashMessage(ctx, "Страница успешно проверена");
        ctx.redirect("/urls/" + url.id());
    }

    private Optional<Url> findUrl(Context ctx) {
        try {
            return urlRepository.findById(Long.parseLong(ctx.pathParam("id")));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private void setFlashMessage(Context ctx, String message) {
        ctx.req().getSession(true).setAttribute(FLASH_SESSION_KEY, message);
    }

    private String consumeFlashMessage(Context ctx) {
        jakarta.servlet.http.HttpSession session = ctx.req().getSession(false);
        if (session == null) {
            return null;
        }
        Object message = session.getAttribute(FLASH_SESSION_KEY);
        session.removeAttribute(FLASH_SESSION_KEY);
        return message instanceof String flashMessage ? flashMessage : null;
    }

    public static boolean isUniqueConstraintViolation(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                for (SQLException current = sqlException;
                        current != null;
                        current = current.getNextException()) {
                    if ("23505".equals(current.getSQLState())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
