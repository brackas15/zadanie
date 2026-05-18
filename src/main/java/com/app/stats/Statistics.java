package com.app.stats;

import java.util.Map;

public record Statistics(int loggedInUsers, Map<String, Long> modificationsPerUser) {

    @Override
    public String toString() {
        var sb = new StringBuilder();
        sb.append("=== Application Statistics ===\n");
        sb.append("Logged-in users: ").append(loggedInUsers).append('\n');
        sb.append("Modifications per user:\n");
        if (modificationsPerUser.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            modificationsPerUser.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(e -> sb.append("  ")
                            .append(e.getKey()).append(": ").append(e.getValue()).append('\n'));
        }
        sb.append("==============================");
        return sb.toString();
    }
}