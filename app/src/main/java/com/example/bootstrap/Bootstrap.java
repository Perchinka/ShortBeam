package com.example.bootstrap;

import com.example.api.HealthRoutes;
import com.example.api.ItemRoutes;
import com.example.application.items.ItemService;
import com.example.config.Config;
import com.example.domain.item.ItemRepository;
import com.example.infrastructure.db.HikariProvider;
import com.example.infrastructure.db.UnitOfWork;
import com.example.infrastructure.item.JdbcItemRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.javalin.Javalin;
import io.javalin.json.JavalinJackson;
import io.javalin.openapi.plugin.OpenApiPlugin;
import io.javalin.openapi.plugin.swagger.SwaggerPlugin;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;

public final class Bootstrap {
  private static final Logger log = LoggerFactory.getLogger(Bootstrap.class);

  public void start() {
    log.info("Starting application bootstrap...");

    Config cfg = loadConfiguration();
    HikariProvider hikari = new HikariProvider(cfg);
    DataSource dataSource = hikari.getDataSource();

    initializeDatabase(dataSource);
    Dependencies deps = createDependencies(dataSource);
    ObjectMapper mapper = createObjectMapper();

    Javalin app = configureJavalin(mapper, cfg);
    registerExceptionHandlers(app);
    registerRequestLogging(app);
    registerRoutes(app, deps, mapper, cfg, dataSource);

    startServer(app, cfg, hikari);
  }

  private Config loadConfiguration() {
    log.info("Bootstrapping configuration...");
    Config cfg = Config.load();
    log.info("Configuration loaded successfully");
    return cfg;
  }

  private void initializeDatabase(DataSource dataSource) {
    log.info("Bootstrapping database...");
    Flyway flyway = Flyway.configure()
        .dataSource(dataSource)
        .locations("classpath:db/migration")
        .load();
    flyway.migrate();
    log.info("Database migrations completed successfully");
  }

  private Dependencies createDependencies(DataSource dataSource) {
    log.info("Bootstrapping dependencies...");
    UnitOfWork.Factory uowFactory = new UnitOfWork.Factory(dataSource);
    ItemRepository itemRepository = new JdbcItemRepository();
    ItemService itemService = new ItemService(itemRepository, uowFactory);
    log.info("Dependencies created successfully");
    return new Dependencies(itemService, uowFactory);
  }

  private ObjectMapper createObjectMapper() {
    ObjectMapper mapper = new ObjectMapper();
    mapper.registerModule(new JavaTimeModule());
    return mapper;
  }

  private OpenApiPlugin configureOpenApiPlugin(Config cfg) {
    log.info("Configuring OpenAPI plugin...");
    return new OpenApiPlugin(pluginConfig -> {
      pluginConfig.withDefinitionConfiguration((version, definition) -> {
        definition.withOpenApiInfo(info -> {
          info.setTitle(cfg.app.name != null ? cfg.app.name : "ShortBeam");
          info.setVersion("1.0");
        });
      });
    });
  }

  private SwaggerPlugin configureSwaggerPlugin(Config cfg) {
    log.info("Configuring Swagger plugin...");
    return new SwaggerPlugin(swagger -> {
      swagger.setDocumentationPath("/openapi");
    });
  }

  private Javalin configureJavalin(ObjectMapper mapper, Config cfg) {
    log.info("Bootstrapping Javalin...");
    Javalin app = Javalin.create(conf -> {
      conf.jsonMapper(new JavalinJackson(mapper, false));
      conf.registerPlugin(configureOpenApiPlugin(cfg));
      conf.registerPlugin(configureSwaggerPlugin(cfg));
    });
    log.info("Javalin configured successfully");
    return app;
  }

  private void registerExceptionHandlers(Javalin app) {
    app.exception(Exception.class, (e, ctx) -> {
      log.error("Unhandled exception on {} {}: {}",
          ctx.method(), ctx.path(), e.getMessage(), e);
      ctx.status(500).json(new ErrorBody("internal_error", e.getMessage()));
    });
  }

  private void registerRequestLogging(Javalin app) {
    app.before(ctx -> {
      ctx.attribute("startTime", System.currentTimeMillis());
    });

    app.after(ctx -> {
      long startTime = ctx.attribute("startTime");
      long duration = System.currentTimeMillis() - startTime;
      log.info("{} {} -> {} ({}ms)",
          ctx.method(), ctx.path(), ctx.status(), duration);
    });
  }

  private void registerRoutes(Javalin app, Dependencies deps, ObjectMapper mapper,
      Config cfg, DataSource dataSource) {
    log.info("Bootstrapping routes...");

    new HealthRoutes(cfg, dataSource).register(app);
    new ItemRoutes(deps.itemService(), mapper).register(app);

    log.info("Routes registered successfully");
  }

  private void startServer(Javalin app, Config cfg, HikariProvider hikari) {
    log.info("Starting server on {}:{}...", cfg.server.host, cfg.server.port);
    app.start(cfg.server.host, cfg.server.port);
    log.info("Server started successfully on {}:{}", cfg.server.host, cfg.server.port);

    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      log.info("Shutting down server...");
      try {
        app.stop();
      } catch (Exception e) {
        log.error("Error stopping server", e);
      }
      hikari.close();
      log.info("Server shutdown complete");
    }));
  }

  private record Dependencies(ItemService itemService, UnitOfWork.Factory uowFactory) {
  }

  public record ErrorBody(String error, String message) {
  }
}
