package hexlet.code.service;

import kong.unirest.HttpResponse;
import kong.unirest.Unirest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;

public final class UrlCheckService {
    private static final int TIMEOUT_MILLIS = 5_000;

    public UrlCheckService() {
        Unirest.config()
                .connectTimeout(TIMEOUT_MILLIS)
                .socketTimeout(TIMEOUT_MILLIS)
                .followRedirects(true);
    }

    public CheckResult check(String url) throws IOException {
        HttpResponse<String> response = Unirest.get(url).asString();
        int statusCode = response.getStatus();
        if (statusCode < 200 || statusCode >= 300) {
            throw new IOException("URL check received HTTP status " + statusCode);
        }

        String html = response.getBody() == null ? "" : response.getBody();
        Document document = Jsoup.parse(html, url);
        Element h1Element = document.selectFirst("h1");
        Element descriptionElement = document.selectFirst("meta[name=description]");
        Element titleElement = document.selectFirst("title");
        String h1 = h1Element == null ? null : h1Element.text();
        String description = descriptionElement == null ? null : descriptionElement.attr("content");
        String title = titleElement == null ? null : document.title();
        return new CheckResult(statusCode, title, h1, description);
    }

    public void close() {
        Unirest.shutDown();
    }

    public record CheckResult(int statusCode, String title, String h1, String description) {
    }
}
