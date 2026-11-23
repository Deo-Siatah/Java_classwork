package com.classwork.drinks.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Builds the pool from a libpq-style {@code DATABASE_URL} so the same value works for dbmate and Spring.
 */
@Configuration
public class DataSourceConfig {

    @Bean
    public DataSource dataSource(Environment environment) {
        String rawUrl = environment.getRequiredProperty("spring.datasource.url");
        PostgresUrl.Parsed parsed = PostgresUrl.parse(rawUrl);

        String username = environment.getProperty("spring.datasource.username", parsed.username());
        String password = environment.getProperty("spring.datasource.password", parsed.password());

        HikariConfig config = new HikariConfig();
        config.setPoolName("drinks-pool");
        config.setJdbcUrl(parsed.jdbcUrl());
        if (username != null) {
            config.setUsername(username);
        }
        if (password != null) {
            config.setPassword(password);
        }
        config.setMaximumPoolSize(environment.getProperty("app.datasource.max-pool-size", Integer.class, 5));
        config.setMinimumIdle(environment.getProperty("app.datasource.min-idle", Integer.class, 1));
        config.setConnectionTimeout(environment.getProperty("app.datasource.connection-timeout-ms", Long.class, 30_000L));
        return new HikariDataSource(config);
    }
}
