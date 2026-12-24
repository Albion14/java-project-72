package hexlet.code.repository;

import javax.sql.DataSource;
import java.util.Objects;

public abstract class BaseRepository {
    protected final DataSource dataSource;

    protected BaseRepository(DataSource dataSource) {
        this.dataSource = Objects.requireNonNull(dataSource);
    }
}
