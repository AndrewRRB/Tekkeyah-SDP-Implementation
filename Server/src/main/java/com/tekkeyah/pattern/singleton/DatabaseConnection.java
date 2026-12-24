package com.tekkeyah.pattern.singleton;

import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * ============================================================================
 * PATTERN : SINGLETON (this class is the SINGLETON)
 * PART    : DatabaseConnection, used by the persistence code of every module
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   The one object that owns the connection pool to the Tekkeyah database.
 *   Opening a second pool would waste SQL Server connections, so the
 *   constructor is private and everyone goes through getInstance().
 *
 * THREAD SAFETY
 *   Double-checked locking: the lock is only taken while the instance does not
 *   exist yet, and "volatile" stops a thread from seeing a half-built object.
 *
 * HOW IT CONNECTS
 *   - config/DatabaseConfig calls open(...) once at startup and hands the pool
 *     to Spring, so every JpaRepository already runs on this instance.
 *   - Code that needs plain JDBC can call getInstance().getConnection() and
 *     must close the connection (try-with-resources) to return it to the pool.
 * ============================================================================
 */
public final class DatabaseConnection {

    private static volatile DatabaseConnection instance;

    private HikariDataSource pool;

    private DatabaseConnection() {}

    public static DatabaseConnection getInstance() {
        if (instance == null) {
            synchronized (DatabaseConnection.class) {
                if (instance == null) {
                    instance = new DatabaseConnection();
                }
            }
        }
        return instance;
    }

    /** Opens the pool. While it is open, further calls return the same pool. */
    public synchronized DataSource open(String url, String username, String password, String driverClassName) {
        if (!isOpen()) {
            HikariDataSource created = new HikariDataSource();
            created.setPoolName("tekkeyah-pool");
            created.setJdbcUrl(url);
            created.setUsername(username);
            created.setPassword(password);
            created.setDriverClassName(driverClassName);
            pool = created;
        }
        return pool;
    }

    public synchronized Connection getConnection() throws SQLException {
        if (!isOpen()) {
            throw new IllegalStateException("the database connection is not open yet");
        }
        return pool.getConnection();
    }

    public synchronized boolean isOpen() {
        return pool != null && !pool.isClosed();
    }

    public synchronized void close() {
        if (pool != null) {
            pool.close();
            pool = null;
        }
    }
}
