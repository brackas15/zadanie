package com.app.service;

import com.app.command.Command;
import com.app.db.ModificationRepository;
import com.app.db.SessionRepository;
import com.app.stats.Statistics;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CommandProcessor implements AutoCloseable {

    private final ExecutorService commandQueue = Executors.newSingleThreadExecutor(
            r -> new Thread(r, "command-processor"));

    private final ExecutorService dbWriter = Executors.newFixedThreadPool(4,
            r -> { Thread t = new Thread(r, "db-writer"); t.setDaemon(true); return t; });

    private final SessionManager sessions;
    private final ModificationTracker modifications;
    private final SessionRepository sessionRepo;
    private final ModificationRepository modificationRepo;

    public CommandProcessor(SessionManager sessions,
                            ModificationTracker modifications,
                            SessionRepository sessionRepo,
                            ModificationRepository modificationRepo) {
        this.sessions = sessions;
        this.modifications = modifications;
        this.sessionRepo = sessionRepo;
        this.modificationRepo = modificationRepo;
    }

    public CompletableFuture<Void> submit(Command command) {
        return CompletableFuture.runAsync(() -> process(command), commandQueue);
    }

    private void process(Command command) {
        switch (command.type()) {
            case LOGIN       -> onLogin(command.userId());
            case LOGOUT      -> onLogout(command.userId());
            case DATA_MODIFY -> onDataModify(command.userId());
            case STATS       -> onStats();
            case EXIT        -> {}
        }
    }

    private void onLogin(String userId) {
        if (sessions.login(userId)) {
            dbWriter.submit(() -> sessionRepo.save(userId, "LOGIN"));
            System.out.println("[LOGIN] " + userId);
        } else {
            System.out.println("[LOGIN ignored – already logged in] " + userId);
        }
    }

    private void onLogout(String userId) {
        if (sessions.logout(userId)) {
            dbWriter.submit(() -> sessionRepo.save(userId, "LOGOUT"));
            System.out.println("[LOGOUT] " + userId);
        } else {
            System.out.println("[LOGOUT ignored – not logged in] " + userId);
        }
    }

    private void onDataModify(String userId) {
        if (!sessions.isLoggedIn(userId)) {
            System.out.println("[DATA_MODIFY ignored – not logged in] " + userId);
            return;
        }
        modifications.record(userId);
        dbWriter.submit(() -> modificationRepo.save(userId));
        System.out.println("[DATA_MODIFY] " + userId);
    }

    private void onStats() {
        System.out.println(new Statistics(sessions.activeCount(), modifications.snapshot()));
    }

    public void shutdown() throws InterruptedException {
        commandQueue.shutdown();
        commandQueue.awaitTermination(30, TimeUnit.SECONDS);
        dbWriter.shutdown();
        dbWriter.awaitTermination(30, TimeUnit.SECONDS);
    }

    @Override
    public void close() throws Exception {
        shutdown();
    }
}
