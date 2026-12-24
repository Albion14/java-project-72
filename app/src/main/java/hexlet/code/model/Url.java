package hexlet.code.model;

import java.sql.Timestamp;

public record Url(long id, String name, Timestamp createdAt) {
}
