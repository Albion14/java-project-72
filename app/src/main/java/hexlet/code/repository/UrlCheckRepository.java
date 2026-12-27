package hexlet.code.repository;

import hexlet.code.model.UrlCheck;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;

public final class UrlCheckRepository extends BaseRepository {
    public UrlCheckRepository(DataSource dataSource) {
        super(dataSource);
    }

    public UrlCheck save(long urlId, int statusCode, String title, String h1, String description) {
        return save(urlId, statusCode, title, h1, description, LocalDateTime.now());
    }

    public UrlCheck save(
            long urlId,
            int statusCode,
            String title,
            String h1,
            String description,
            LocalDateTime createdAt) {
        String sql =
                "INSERT INTO url_checks (url_id, status_code, title, h1, description, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, urlId);
            statement.setInt(2, statusCode);
            statement.setString(3, title);
            statement.setString(4, h1);
            statement.setString(5, description);
            statement.setTimestamp(6, Timestamp.valueOf(createdAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException(
                            "Database did not return a generated URL check ID");
                }
                return new UrlCheck(
                        keys.getLong(1), statusCode, title, h1, description, urlId, createdAt);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save URL check", exception);
        }
    }

    public List<UrlCheck> findByUrlId(long urlId) {
        String sql =
                "SELECT id, url_id, status_code, title, h1, description, created_at "
                        + "FROM url_checks WHERE url_id = ? ORDER BY created_at DESC, id DESC";
        List<UrlCheck> checks = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, urlId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    checks.add(mapCheck(resultSet));
                }
            }
            return checks;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not get URL checks", exception);
        }
    }

    public List<UrlCheck> findLatestByUrlIds() {
        String sql =
                "SELECT id, url_id, status_code, title, h1, description, created_at FROM ("
                        + "SELECT id, url_id, status_code, title, h1, description, created_at, "
                        + "ROW_NUMBER() OVER (PARTITION BY url_id ORDER BY created_at DESC, id DESC) AS row_num "
                        + "FROM url_checks) latest WHERE row_num = 1";
        List<UrlCheck> checks = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                checks.add(mapCheck(resultSet));
            }
            return checks;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not get latest URL checks", exception);
        }
    }

    private UrlCheck mapCheck(ResultSet resultSet) throws SQLException {
        return new UrlCheck(
                resultSet.getLong("id"),
                resultSet.getInt("status_code"),
                resultSet.getString("title"),
                resultSet.getString("h1"),
                resultSet.getString("description"),
                resultSet.getLong("url_id"),
                resultSet.getTimestamp("created_at").toLocalDateTime());
    }
}
