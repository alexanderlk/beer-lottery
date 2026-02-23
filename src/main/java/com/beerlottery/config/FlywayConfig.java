package com.beerlottery.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayProperties;
import org.springframework.boot.r2dbc.autoconfigure.R2dbcProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Manual Flyway configuration required because this app uses R2DBC (reactive),
 * which means no JDBC DataSource is auto-configured — so Spring Boot's Flyway
 * auto-configuration has nothing to connect with.
 *
 * We derive the JDBC URL from the R2DBC URL as a fallback, but prefer an
 * explicit spring.flyway.url if one is set (useful in tests via @DynamicPropertySource).
 */
@Configuration
@EnableConfigurationProperties({FlywayProperties.class, R2dbcProperties.class})
public class FlywayConfig {

    @Bean(initMethod = "migrate")
    public Flyway flyway(FlywayProperties flywayProperties, R2dbcProperties r2dbcProperties) {
        String jdbcUrl = flywayProperties.getUrl() != null
                ? flywayProperties.getUrl()
                : r2dbcProperties.getUrl().replace("r2dbc:postgresql", "jdbc:postgresql");

        String user = flywayProperties.getUser() != null
                ? flywayProperties.getUser()
                : r2dbcProperties.getUsername();

        String password = flywayProperties.getPassword() != null
                ? flywayProperties.getPassword()
                : r2dbcProperties.getPassword();

        return Flyway.configure()
                .dataSource(jdbcUrl, user, password)
                .locations(flywayProperties.getLocations().toArray(new String[0]))
                .load();
    }
}
