package com.app.db;

import org.h2.jdbcx.JdbcConnectionPool;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager implements AutoCloseable {

    private final JdbcConnectionPool pool;

    public DatabaseManager(String jdbcUrl) throws SQLException {
        pool = JdbcConnectionPool.create(jdbcUrl, "sa", "");
        pool.setMaxConnections(20);
        initSchema();
    }

    private void initSchema() throws SQLException {
        try (Connection c = getConnection(); Statement s = c.createStatement()) {
            s.execute("""
                    CREATE TABLE IF NOT EXISTS user_sessions (
                        id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
                        user_id    VARCHAR(255) NOT NULL,
                        event_type VARCHAR(10)  NOT NULL,
                        event_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS data_modifications (
                        id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
                        user_id     VARCHAR(255) NOT NULL,
                        modified_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
                    )""");
        }
    }

    public Connection getConnection() throws SQLException {
        return pool.getConnection();
    }

    @Override
    public void close() {
        pool.dispose();
    }
}
