package com.example.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.moandjiezana.toml.Toml;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class Config {
    public final Server server;
    public final App app;
    public final Database database;

    private Config(Server server, App app, Database database) {
        this.server = server;
        this.app = app;
        this.database = database;
    }

    public static Config load() {
        String env = System.getenv().getOrDefault("ENV", "dev");

        Config base = fromYamlResource("/application.yaml");
        Config overlayYaml = fromYamlResource("/application-" + env + ".yaml");
        Config overlayToml = fromTomlResource("/application.toml");

        Config merged = merge(base, overlayYaml);
        if (overlayToml != null) {
            merged = merge(merged, overlayToml);
        }

        validate(merged);
        return merged;
    }

    private static void validate(Config cfg) {
        if (cfg.server.host == null || cfg.server.host.isBlank()) {
            throw new IllegalStateException("server.host is required");
        }
        if (cfg.server.port <= 0) {
            throw new IllegalStateException("server.port must be > 0");
        }
        if (cfg.database.url == null || cfg.database.url.isBlank()) {
            throw new IllegalStateException("database.url is required");
        }
        if (cfg.database.user == null) {
            throw new IllegalStateException("database.user is required");
        }
    }

    private static Config merge(Config base, Config overlay) {
        if (base == null) return overlay;
        if (overlay == null) return base;

        Server sBase = base.server;
        Server sOv = overlay.server;
        Server server = (sBase == null && sOv == null) ? null : new Server(
            (sOv != null && sOv.host != null) ? sOv.host : (sBase != null ? sBase.host : null),
            (sOv != null && sOv.port > 0) ? sOv.port : (sBase != null ? sBase.port : 0)
        );

        App aBase = base.app;
        App aOv = overlay.app;
        App app = (aBase == null && aOv == null) ? null : new App(
            (aOv != null && aOv.name != null) ? aOv.name : (aBase != null ? aBase.name : null),
            (aOv != null && aOv.logLevel != null) ? aOv.logLevel : (aBase != null ? aBase.logLevel : null),
            (aOv != null && aOv.env != null) ? aOv.env : (aBase != null ? aBase.env : null),
            (aOv != null && aOv.readinessDbCheck != null) ? aOv.readinessDbCheck : (aBase != null ? aBase.readinessDbCheck : null)
        );

        Database dBase = base.database;
        Database dOv = overlay.database;
        Database db = (dBase == null && dOv == null) ? null : new Database(
            (dOv != null && dOv.url != null) ? dOv.url : (dBase != null ? dBase.url : null),
            (dOv != null && dOv.user != null) ? dOv.user : (dBase != null ? dBase.user : null),
            (dOv != null && dOv.password != null) ? dOv.password : (dBase != null ? dBase.password : null),
            (dOv != null && dOv.maximumPoolSize > 0) ? dOv.maximumPoolSize : (dBase != null ? dBase.maximumPoolSize : 0)
        );
        return new Config(server, app, db);
    }

    private static Config fromYamlResource(String path) {
        try (InputStream in = Config.class.getResourceAsStream(path)) {
            if (in == null) return null;
            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            mapper.findAndRegisterModules();
            FileConfig fc = mapper.readValue(in, FileConfig.class);
            return new Config(fc.server, fc.app, fc.database);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load YAML config: " + path, e);
        }
    }

    private static Config fromTomlResource(String path) {
        try (InputStream in = Config.class.getResourceAsStream(path)) {
            if (in == null) return null;
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Toml toml = new Toml().read(text);
            Server server = new Server(
                toml.getString("server.host", null),
                Math.toIntExact(toml.getLong("server.port", 0L))
            );
            App app = new App(
                toml.getString("app.name", null),
                toml.getString("app.logLevel", null),
                toml.getString("app.env", null),
                toml.getBoolean("app.readinessDbCheck")
            );
            Database db = new Database(
                toml.getString("database.url", null),
                toml.getString("database.user", null),
                toml.getString("database.password", null),
                Math.toIntExact(toml.getLong("database.maximumPoolSize", 0L))
            );
            return new Config(server, app, db);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load TOML config: " + path, e);
        }
    }

    // DTO for file loading only
    public static final class FileConfig {
        public Server server;
        public App app;
        public Database database;
        public FileConfig() {}
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Server {
        public final String host;
        public final int port;

        public Server() { this(null, 0); }
        public Server(String host, int port) {
            this.host = host;
            this.port = port;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class App {
        public final String name;
        public final String logLevel;
        public final String env;
        public final Boolean readinessDbCheck;

        public App() { this(null, null, null, null); }
        public App(String name, String logLevel, String env, Boolean readinessDbCheck) {
            this.name = name;
            this.logLevel = logLevel;
            this.env = env;
            this.readinessDbCheck = readinessDbCheck;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Database {
        public final String url;
        public final String user;
        public final String password;
        public final int maximumPoolSize;

        public Database() { this(null, null, null, 0); }
        public Database(String url, String user, String password, int maximumPoolSize) {
            this.url = url;
            this.user = user;
            this.password = password;
            this.maximumPoolSize = maximumPoolSize;
        }
    }
}


