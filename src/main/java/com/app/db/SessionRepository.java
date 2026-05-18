package com.app.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SessionRepository {

    private static final String INSERT =
            "INSERT INTO user_sessions (user_id, event_type) VALUES (?, ?)";

    private final DatabaseManager db;

    public SessionRepository(DatabaseManager db) {
        this.db = db;
    }

    public void save(String userId, String eventType) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(INSERT)) {
            ps.setString(1, userId);
            ps.setString(2, eventType);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.printf("[DB ERROR] session event [%s/%s]: %s%n",
                    userId, eventType, e.getMessage());
        }
    }
}