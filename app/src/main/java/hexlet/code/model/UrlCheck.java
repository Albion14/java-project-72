package hexlet.code.model;

import java.sql.Timestamp;

public record UrlCheck(
        long id,
        int statusCode,
        String title,
        String h1,
        String description,
        long urlId,
        Timestamp createdAt) {
}
