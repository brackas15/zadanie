package com.app.service;

import com.app.command.CommandParser;
import com.app.command.CommandType;
import com.app.db.DatabaseManager;
import com.app.db.ModificationRepository;
import com.app.db.SessionRepository;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.SQLException;

public class ApplicationService implements AutoCloseable {

    private final DatabaseManager db;
    private final CommandProcessor processor;
    private final CommandParser parser = new CommandParser();

    public ApplicationService(String jdbcUrl) throws SQLException {
        db = new DatabaseManager(jdbcUrl);
        SessionManager sessions = new SessionManager();
        ModificationTracker modifications = new ModificationTracker();
        processor = new CommandProcessor(
                sessions, modifications,
                new SessionRepository(db), new ModificationRepository(db));
    }

    public void run() throws IOException, InterruptedException {
        System.out.println("Ready. Supported commands: LOGIN(id)  LOGOUT(id)  DATA_MODIFY(id)  STATS()  EXIT()");

        try (var reader = new BufferedReader(new InputStreamReader(System.in))) {
            String line;
            while ((line = reader.readLine()) != null) {
                var cmd = parser.parse(line);
                if (cmd.isEmpty()) {
                    System.err.println("[UNKNOWN COMMAND ignored] " + line);
                    continue;
                }
                if (cmd.get().type() == CommandType.EXIT) {
                    System.out.println("EXIT received – draining queue…");
                    processor.shutdown();
                    return;
                }
                processor.submit(cmd.get());
            }
        }
        processor.shutdown();
    }

    @Override
    public void close() throws Exception {
        processor.close();
        db.close();
    }
}
