package com.app;

import com.app.service.ApplicationService;

public class Main {

    public static void main(String[] args) {
        String jdbcUrl = System.getProperty("db.url", "jdbc:h2:./data/appdb");

        try (ApplicationService service = new ApplicationService(jdbcUrl)) {
            service.run();
        } catch (Exception e) {
            System.err.println("Fatal error: " + e.getMessage());
            System.exit(1);
        }

        System.out.println("Application terminated.");
    }
}
