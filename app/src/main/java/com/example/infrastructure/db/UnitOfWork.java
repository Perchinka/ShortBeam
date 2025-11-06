package com.example.infrastructure.db;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Function;

public interface UnitOfWork extends AutoCloseable {
    Connection getConnection();
    void commit();
    void rollback();
    @Override void close();

    final class Factory {
        private final DataSource dataSource;
        public Factory(DataSource dataSource) {
            this.dataSource = Objects.requireNonNull(dataSource);
        }

        public UnitOfWork create() {
            try {
                Connection c = dataSource.getConnection();
                c.setAutoCommit(false);
                return new Impl(c);
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to open connection", e);
            }
        }

        public <T> T withTransaction(Function<UnitOfWork, T> work) {
            try (UnitOfWork uow = create()) {
                T result = work.apply(uow);
                uow.commit();
                return result;
            } catch (RuntimeException ex) {
                throw ex;
            }
        }
    }

    final class Impl implements UnitOfWork {
        private final Connection connection;
        private boolean closed = false;
        Impl(Connection connection) { this.connection = connection; }
        public Connection getConnection() { return connection; }
        public void commit() {
            try { connection.commit(); } catch (SQLException e) { throw new IllegalStateException(e); }
        }
        public void rollback() {
            try { connection.rollback(); } catch (SQLException e) { throw new IllegalStateException(e); }
        }
        public void close() {
            if (closed) return;
            try { connection.close(); } catch (SQLException e) { throw new IllegalStateException(e); }
            closed = true;
        }
    }
}


