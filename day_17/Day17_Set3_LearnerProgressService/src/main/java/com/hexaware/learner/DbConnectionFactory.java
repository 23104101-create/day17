package com.hexaware.learner;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/** A pool reuses physical database connections; callers borrow and close logical connections. */
public final class DbConnectionFactory implements AutoCloseable {
    private final HikariDataSource dataSource;

    public DbConnectionFactory() {
        String url = env("DB_URL", "jdbc:mysql://localhost:3306/learner_db?serverTimezone=UTC");
        String user = env("DB_USER", "root");
        String password = env("DB_PASSWORD", "change_me");
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(5000);
        config.setPoolName("LearnerPool");
        this.dataSource = new HikariDataSource(config);
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    public Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    @Override public void close() { dataSource.close(); }
}
