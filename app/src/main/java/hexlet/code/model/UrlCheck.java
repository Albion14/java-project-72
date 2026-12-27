package hexlet.code.model;

import java.time.LocalDateTime;

public record UrlCheck(
        long id,
        int statusCode,
        String title,
        String h1,
        String description,
        long urlId,
        LocalDateTime createdAt) {}
