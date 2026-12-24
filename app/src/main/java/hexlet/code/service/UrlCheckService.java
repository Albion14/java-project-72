package hexlet.code.service;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.io.IOException;

public final class UrlCheckService {
    private static final int TIMEOUT_MILLIS = 5_000;

    public CheckResult check(String url) throws IOException {
        Connection.Response response = Jsoup.connect(url)
                .timeout(TIMEOUT_MILLIS)
                .followRedirects(true)
                .ignoreHttpErrors(true)
                .execute();
        int statusCode = response.statusCode();
        if (statusCode < 200 || statusCode >= 300) {
            throw new IOException("URL check received HTTP status " + statusCode);
        }

        Document document = response.parse();
        Element h1Element = document.selectFirst("h1");
        Element descriptionElement = document.selectFirst("meta[name=description]");
        String h1 = h1Element == null ? null : h1Element.text();
        String description = descriptionElement == null ? null : descriptionElement.attr("content");
        return new CheckResult(statusCode, document.title(), h1, description);
    }

    public record CheckResult(int statusCode, String title, String h1, String description) {
    }
}
