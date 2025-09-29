package egss.chatapp.services;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import egss.chatapp.config.AppConfig;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class DBConnection {
    private static volatile HikariDataSource dataSource;
    private static volatile boolean isInitialized = false;

    // Remove static initializer block to avoid blocking class loading
    private static void initialize() {
        if (!isInitialized) {
            synchronized (DBConnection.class) {
                if (!isInitialized) {
                    try {
                        HikariConfig config = new HikariConfig();
                        config.setJdbcUrl(AppConfig.DB_URL);
                        config.setUsername(AppConfig.DB_USER);
                        config.setPassword(AppConfig.DB_PASSWORD);

                        // Reduced initial pool size for faster startup
                        config.setMaximumPoolSize(10); // Reduced from 20
                        config.setMinimumIdle(2); // Reduced from 5
                        config.setConnectionTimeout(10000); // Reduced from 30000
                        config.setIdleTimeout(600000);
                        config.setMaxLifetime(1800000);
                        config.setLeakDetectionThreshold(60000);

                        // Pool will grow as needed
                        config.setInitializationFailTimeout(5000); // Fail fast if DB not available

                        // MySQL specific optimizations
                        config.addDataSourceProperty("cachePrepStmts", "true");
                        config.addDataSourceProperty("prepStmtCacheSize", "250");
                        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
                        config.addDataSourceProperty("useServerPrepStmts", "true");
                        config.addDataSourceProperty("useLocalSessionState", "true");
                        config.addDataSourceProperty("rewriteBatchedStatements", "true");
                        config.addDataSourceProperty("cacheResultSetMetadata", "true");
                        config.addDataSourceProperty("cacheServerConfiguration", "true");
                        config.addDataSourceProperty("elideSetAutoCommits", "true");
                        config.addDataSourceProperty("maintainTimeStats", "false");

                        dataSource = new HikariDataSource(config);
                        isInitialized = true;
                        System.out.println("Database connection pool initialized successfully");
                    } catch (Exception e) {
                        System.err.println("Failed to initialize database connection pool: " + e.getMessage());
                        throw new RuntimeException("Database initialization failed", e);
                    }
                }
            }
        }
    }

    public static Connection getConnection() throws SQLException {
        if (!isInitialized) {
            initialize();
        }
        return dataSource.getConnection();
    }

    public static DataSource getDataSource() {
        if (!isInitialized) {
            initialize();
        }
        return dataSource;
    }

    public static void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}