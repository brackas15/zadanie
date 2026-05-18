package com.app.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {

    private final Set<String> active = ConcurrentHashMap.newKeySet();

    public boolean login(String userId) {
        return active.add(userId);
    }

    public boolean logout(String userId) {
        return active.remove(userId);
    }

    public boolean isLoggedIn(String userId) {
        return active.contains(userId);
    }

    public int activeCount() {
        return active.size();
    }
}
