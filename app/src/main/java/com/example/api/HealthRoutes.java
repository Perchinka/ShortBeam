package com.example.api;

import com.example.config.Config;
import io.javalin.Javalin;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;

public final class HealthRoutes {
    private final Config config;
    private final DataSource dataSource;

    public HealthRoutes(Config config, DataSource dataSource) {
        this.config = config;
        this.dataSource = dataSource;
    }

    public void register(Javalin app) {
        app.get("/health", ctx -> ctx.result("ok"));
        app.get("/ready", ctx -> {
            if (Boolean.TRUE.equals(config.app.readinessDbCheck)) {
                try (Connection c = dataSource.getConnection()) {
                    try (ResultSet rs = c.createStatement().executeQuery("SELECT 1")) {
                        if (rs.next()) {
                            ctx.result("ready");
                        } else {
                            ctx.status(500).result("db not ready");
                        }
                    }
                }
            } else {
                ctx.result("ready");
            }
        });
    }
}


