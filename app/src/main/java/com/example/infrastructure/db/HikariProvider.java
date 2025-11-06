package com.example.infrastructure.db;

import com.example.config.Config;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

public final class HikariProvider {
    private final HikariDataSource dataSource;

    public HikariProvider(Config config) {
        HikariConfig hc = new HikariConfig();
        hc.setJdbcUrl(config.database.url);
        hc.setUsername(config.database.user);
        hc.setPassword(config.database.password);
        hc.setMaximumPoolSize(config.database.maximumPoolSize > 0 ? config.database.maximumPoolSize : 10);
        hc.setAutoCommit(false);
        this.dataSource = new HikariDataSource(hc);
    }

    public DataSource getDataSource() {
        return dataSource;
    }

    public void close() {
        dataSource.close();
    }
}


