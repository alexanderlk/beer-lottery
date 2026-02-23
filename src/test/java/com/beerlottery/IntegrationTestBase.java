package com.beerlottery;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for all integration tests.
 *
 * HOW TESTCONTAINERS WORKS HERE:
 *
 *  1. @Testcontainers tells JUnit 5 to look for @Container fields and manage
 *     their lifecycle automatically.
 *
 *  2. @Container on a static field means ONE container is started before
 *     any test in the whole suite and stopped when the JVM shuts down.
 *     This is the recommended approach — starting a fresh Postgres per test
 *     class would be very slow (3-5 seconds each time).
 *
 *  3. @DynamicPropertySource runs before the Spring context is created and
 *     overrides the r2dbc/flyway URLs with the actual host:port that
 *     Testcontainers assigned (it always uses a random free port on the host
 *     to avoid collisions with your local Postgres).
 *
 *  4. The Spring context is shared across all test classes that extend this
 *     base (Spring caches it). That's why we truncate the table in @BeforeEach
 *     instead of relying on a fresh DB — it's much faster.
 *
 * WHAT YOU NEED:
 *  - Docker must be running (Docker Desktop on Windows, or the Docker daemon
 *    in WSL2). Testcontainers will pull postgres:17-alpine automatically on
 *    the first run if it's not already cached locally.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
public abstract class IntegrationTestBase {

    // One shared Postgres container for the entire test suite
    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17-alpine")
                    .withDatabaseName("beerlottery")
                    .withUsername("beerlottery")
                    .withPassword("beerlottery");

    /**
     * Runs once before the Spring context is built.
     * Injects the container's actual host/port into Spring's properties,
     * overriding whatever is in application.properties.
     * Flyway also gets a JDBC URL pointing to the same container.
     */
    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        // R2DBC URL for reactive runtime
        registry.add("spring.r2dbc.url", () ->
                "r2dbc:postgresql://%s:%d/%s".formatted(
                        POSTGRES.getHost(),
                        POSTGRES.getMappedPort(5432),
                        POSTGRES.getDatabaseName()));
        registry.add("spring.r2dbc.username", POSTGRES::getUsername);
        registry.add("spring.r2dbc.password", POSTGRES::getPassword);

        // Datasource for Flyway (Spring Boot 4 uses spring.datasource, not spring.flyway.url)
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    // Clean the table before every test so each test starts with a blank slate.
    // Much faster than restarting the container or the Spring context.
    @Autowired
    private DatabaseClient databaseClient;

    @BeforeEach
    void cleanDatabase() {
        databaseClient.sql("DELETE FROM ticket")
                .fetch()
                .rowsUpdated()
                .block();
    }
}
