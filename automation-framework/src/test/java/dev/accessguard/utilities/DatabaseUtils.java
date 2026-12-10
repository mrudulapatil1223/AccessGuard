package dev.accessguard.utilities;

import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;

public final class DatabaseUtils {
    private DatabaseUtils() {}

    public static String scalar(String sql, String... values) throws SQLException {
        String url = Objects.requireNonNull(System.getenv("AG_TEST_DB_URL"), "Set AG_TEST_DB_URL for JDBC tests");
        try (var connection = DriverManager.getConnection(url,
                System.getenv().getOrDefault("AG_TEST_DB_USER", "sa"),
                System.getenv().getOrDefault("AG_TEST_DB_PASSWORD", ""));
             var statement = connection.prepareStatement(sql)) {
            connection.setReadOnly(true);
            for (int index = 0; index < values.length; index++) statement.setString(index + 1, values[index]);
            try (var result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }
}
