package com.tekkeyah.config;

import com.tekkeyah.pattern.singleton.DatabaseConnection;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.jdbc.autoconfigure.DataSourceProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Makes Spring Data / Hibernate use the pool owned by the DatabaseConnection
 * SINGLETON. The settings still come from spring.datasource.* (see
 * application.properties); the username and password come from the environment
 * or from a local .env file that is never committed.
 */
@Configuration
@EnableConfigurationProperties(DataSourceProperties.class)
public class DatabaseConfig {

    // Spring closes the pool on shutdown because HikariDataSource is Closeable.
    @Bean
    public DataSource dataSource(DataSourceProperties settings) {
        return DatabaseConnection.getInstance().open(
                settings.determineUrl(),
                settings.determineUsername(),
                settings.determinePassword(),
                settings.determineDriverClassName());
    }
}
