package hexlet.code.database;

import hexlet.code.model.Url;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTest {
    @Test
    void usesH2ByDefaultAndCreatesReusableUrlsTable() throws SQLException {
        String defaultUrl = Database.resolveJdbcUrl(null);
        assertEquals("jdbc:h2:mem:project;DB_CLOSE_DELAY=-1", defaultUrl);

        String isolatedUrl = "jdbc:h2:mem:database-test-" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        try (Database database = Database.create(isolatedUrl)) {
            database.initializeSchema();
            database.initializeSchema();

            try (Connection connection = database.getDataSource().getConnection()) {
                Set<String> columns = new HashSet<>();
                try (ResultSet result = connection.getMetaData().getColumns(null, null, "URLS", null)) {
                    while (result.next()) {
                        columns.add(result.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                    }
                }
                assertTrue(columns.containsAll(Set.of("id", "name", "created_at")));

                Timestamp createdAt = Timestamp.valueOf("2026-12-23 10:11:12.123456");
                String name = "https://hexlet.io";
                long id;
                try (PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO urls (name, created_at) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    insert.setString(1, name);
                    insert.setTimestamp(2, createdAt);
                    assertEquals(1, insert.executeUpdate());
                    try (ResultSet keys = insert.getGeneratedKeys()) {
                        assertTrue(keys.next());
                        id = keys.getLong(1);
                    }
                }

                assertTrue(id > 0);
                try (PreparedStatement duplicate = connection.prepareStatement(
                        "INSERT INTO urls (name, created_at) VALUES (?, ?)")) {
                    duplicate.setString(1, name);
                    duplicate.setTimestamp(2, createdAt);
                    assertThrows(SQLException.class, duplicate::executeUpdate);
                }
                try (PreparedStatement select = connection.prepareStatement(
                        "SELECT id, name, created_at FROM urls WHERE id = ?")) {
                    select.setLong(1, id);
                    try (ResultSet row = select.executeQuery()) {
                        assertTrue(row.next());
                        Url url = new Url(row.getLong("id"), row.getString("name"), row.getTimestamp("created_at"));
                        assertEquals(id, url.id());
                        assertEquals(name, url.name());
                        assertEquals(createdAt, url.createdAt());
                    }
                }
            }
        }
    }
}
