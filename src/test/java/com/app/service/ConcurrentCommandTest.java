package com.app.service;

import com.app.command.Command;
import com.app.command.CommandType;
import com.app.db.DatabaseManager;
import com.app.db.ModificationRepository;
import com.app.db.SessionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConcurrentCommandTest {

    private static final int USER_COUNT = 8;
    private static final int MODS_PER_USER = 200;

    private DatabaseManager db;
    private SessionManager sessions;
    private ModificationTracker modifications;
    private CommandProcessor processor;

    @BeforeEach
    void setUp() throws SQLException {
        String url = "jdbc:h2:mem:conctest" + System.nanoTime() + ";DB_CLOSE_DELAY=-1";
        db = new DatabaseManager(url);
        sessions = new SessionManager();
        modifications = new ModificationTracker();
        processor = new CommandProcessor(sessions, modifications,
                new SessionRepository(db), new ModificationRepository(db));
    }

    @AfterEach
    void tearDown() throws Exception {
        processor.close();
        db.close();
    }

    @Test
    void concurrentSubmissions_allModificationsAreRecorded() throws Exception {
        List<CompletableFuture<Void>> loginFutures = new ArrayList<>();
        for (int i = 0; i < USER_COUNT; i++) {
            loginFutures.add(processor.submit(new Command(CommandType.LOGIN, "user" + i)));
        }
        CompletableFuture.allOf(loginFutures.toArray(new CompletableFuture[0])).join();

        ExecutorService submitters = Executors.newFixedThreadPool(USER_COUNT);
        CountDownLatch ready = new CountDownLatch(USER_COUNT);
        CountDownLatch start = new CountDownLatch(1);

        for (int i = 0; i < USER_COUNT; i++) {
            final String userId = "user" + i;
            submitters.submit(() -> {
                ready.countDown();
                try {
                    start.await();
                    for (int j = 0; j < MODS_PER_USER; j++) {
                        processor.submit(new Command(CommandType.DATA_MODIFY, userId));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }

        assertTrue(ready.await(5, TimeUnit.SECONDS));
        start.countDown();

        submitters.shutdown();
        assertTrue(submitters.awaitTermination(10, TimeUnit.SECONDS));

        processor.shutdown();

        var counts = modifications.snapshot();
        for (int i = 0; i < USER_COUNT; i++) {
            assertEquals(MODS_PER_USER, counts.getOrDefault("user" + i, 0L),
                    "Lost modifications for user" + i);
        }
    }
}
