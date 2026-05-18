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
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CommandProcessorTest {

    private static final AtomicInteger DB_SEQ = new AtomicInteger();

    private DatabaseManager db;
    private SessionManager sessions;
    private ModificationTracker modifications;
    private CommandProcessor processor;

    @BeforeEach
    void setUp() throws SQLException {
        String url = "jdbc:h2:mem:test" + DB_SEQ.incrementAndGet() + ";DB_CLOSE_DELAY=-1";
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
    void login_newUser_isRegistered() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.shutdown();

        assertTrue(sessions.isLoggedIn("alice"));
        assertEquals(1, sessions.activeCount());
    }

    @Test
    void login_duplicateUser_isIgnoredSecondTime() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.shutdown();

        assertEquals(1, sessions.activeCount());
    }

    @Test
    void logout_loggedInUser_removesSession() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.LOGOUT, "alice"));
        processor.shutdown();

        assertFalse(sessions.isLoggedIn("alice"));
        assertEquals(0, sessions.activeCount());
    }

    @Test
    void logout_userNotLoggedIn_isIgnored() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGOUT, "ghost"));
        processor.shutdown();

        assertEquals(0, sessions.activeCount());
    }

    @Test
    void dataModify_loggedInUser_recordsEachCallSeparately() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "alice"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "alice"));
        processor.shutdown();

        assertEquals(2L, modifications.snapshot().getOrDefault("alice", 0L));
    }

    @Test
    void dataModify_userNotLoggedIn_isIgnored() throws InterruptedException {
        processor.submit(new Command(CommandType.DATA_MODIFY, "ghost"));
        processor.shutdown();

        assertEquals(0, modifications.snapshot().size());
    }

    @Test
    void dataModify_afterLogout_isIgnored() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.LOGOUT, "alice"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "alice"));
        processor.shutdown();

        assertEquals(0L, modifications.snapshot().getOrDefault("alice", 0L));
    }

    @Test
    void multipleUsers_haveIndependentSessionsAndCounts() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.LOGIN, "bob"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "alice"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "bob"));
        processor.submit(new Command(CommandType.DATA_MODIFY, "bob"));
        processor.submit(new Command(CommandType.LOGOUT, "alice"));
        processor.shutdown();

        assertFalse(sessions.isLoggedIn("alice"));
        assertTrue(sessions.isLoggedIn("bob"));
        assertEquals(1L, modifications.snapshot().getOrDefault("alice", 0L));
        assertEquals(2L, modifications.snapshot().getOrDefault("bob", 0L));
    }

    @Test
    void reloginAfterLogout_isAllowed() throws InterruptedException {
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.submit(new Command(CommandType.LOGOUT, "alice"));
        processor.submit(new Command(CommandType.LOGIN, "alice"));
        processor.shutdown();

        assertTrue(sessions.isLoggedIn("alice"));
    }
}
