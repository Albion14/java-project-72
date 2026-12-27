package hexlet.code.repository;

import hexlet.code.model.Url;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.sql.DataSource;

public final class UrlRepository extends BaseRepository {
    public UrlRepository(DataSource dataSource) {
        super(dataSource);
    }

    public Url save(String name) {
        return save(name, LocalDateTime.now());
    }

    public Url save(String name, LocalDateTime createdAt) {
        String sql = "INSERT INTO urls (name, created_at) VALUES (?, ?)";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement =
                        connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.setTimestamp(2, Timestamp.valueOf(createdAt));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new IllegalStateException("Database did not return a generated URL ID");
                }
                return new Url(keys.getLong(1), name, createdAt);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not save URL", exception);
        }
    }

    public Optional<Url> findByName(String name) {
        String sql = "SELECT id, name, created_at FROM urls WHERE name = ?";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapUrl(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find URL by name", exception);
        }
    }

    public Optional<Url> findById(long id) {
        String sql = "SELECT id, name, created_at FROM urls WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapUrl(resultSet)) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not find URL by ID", exception);
        }
    }

    public List<Url> findAll() {
        String sql = "SELECT id, name, created_at FROM urls ORDER BY created_at DESC, id DESC";
        List<Url> urls = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                urls.add(mapUrl(resultSet));
            }
            return urls;
        } catch (SQLException exception) {
            throw new IllegalStateException("Could not get URLs", exception);
        }
    }

    private Url mapUrl(ResultSet resultSet) throws SQLException {
        return new Url(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                resultSet.getTimestamp("created_at").toLocalDateTime());
    }
}
