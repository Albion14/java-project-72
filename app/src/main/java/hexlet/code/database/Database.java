package hexlet.code.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.sql.DataSource;

public final class Database implements AutoCloseable {
    static final String DEFAULT_JDBC_URL = "jdbc:h2:mem:project;DB_CLOSE_DELAY=-1";

    private static final String JDBC_DATABASE_URL_ENV = "JDBC_DATABASE_URL";

    private final HikariDataSource dataSource;

    private final AtomicBoolean closed = new AtomicBoolean();

    private Database(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    public static Database create() {
        return create(resolveJdbcUrl(System.getenv(JDBC_DATABASE_URL_ENV)));
    }

    public static Database create(String jdbcUrl) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(jdbcUrl);
        config.setPoolName("project-pool");
        config.setMinimumIdle(0);
        return new Database(new HikariDataSource(config));
    }

    static String resolveJdbcUrl(String configuredUrl) {
        return configuredUrl == null ? DEFAULT_JDBC_URL : configuredUrl;
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    public void initializeSchema() {
        try (InputStream schemaStream =
                Database.class.getClassLoader().getResourceAsStream("schema.sql")) {
            if (schemaStream == null) {
                throw new IllegalStateException(
                        "Database schema resource schema.sql was not found");
            }

            String schema = new String(schemaStream.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection connection = dataSource.getConnection();
                    Statement statement = connection.createStatement()) {
                statement.execute(schema);
            }
        } catch (IOException | SQLException exception) {
            throw new IllegalStateException("Database schema initialization failed", exception);
        }
    }

    @Override
    public void close() {
        if (closed.compareAndSet(false, true)) {
            dataSource.close();
        }
    }
}
