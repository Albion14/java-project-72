package hexlet.code.model;

import java.time.LocalDateTime;

public record Url(long id, String name, LocalDateTime createdAt) {}
