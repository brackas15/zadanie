package com.app.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ModificationRepository {

    private static final String INSERT =
            "INSERT INTO data_modifications (user_id) VALUES (?)";

    private final DatabaseManager db;

    public ModificationRepository(DatabaseManager db) {
        this.db = db;
    }

    public void save(String userId) {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(INSERT)) {
            ps.setString(1, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.printf("[DB ERROR] modification for [%s]: %s%n", userId, e.getMessage());
        }
    }
}