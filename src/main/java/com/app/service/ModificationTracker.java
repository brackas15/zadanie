package com.app.service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class ModificationTracker {

    private final ConcurrentHashMap<String, AtomicLong> counts = new ConcurrentHashMap<>();

    public void record(String userId) {
        counts.computeIfAbsent(userId, k -> new AtomicLong()).incrementAndGet();
    }

    public Map<String, Long> snapshot() {
        return counts.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, e -> e.getValue().get()));
    }
}
