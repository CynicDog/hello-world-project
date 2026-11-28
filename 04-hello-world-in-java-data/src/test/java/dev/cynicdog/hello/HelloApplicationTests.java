package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Integration test against a REAL PostgreSQL started by Testcontainers.
 * {@code @ServiceConnection} hands the container's JDBC URL and credentials to Spring Boot,
 * so no datasource properties are needed. Skipped on machines without Docker.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Testcontainers(disabledWithoutDocker = true)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class HelloApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:18");

    @Autowired
    Flyway flyway;

    @Autowired
    TestRestTemplate http;

    @LocalServerPort
    int port;

    @Test
    @Order(1)
    void flywayAppliedBothMigrations() {
        assertThat(flyway.info().applied()).hasSize(2);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("2");
    }

    @Test
    @Order(2)
    void seededMessageIsHelloWorld() {
        assertThat(http.getForObject("/", String.class)).isEqualTo("Hello, World!");
    }

    @Test
    @Order(3)
    void postedMessageBecomesTheLatest() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.TEXT_PLAIN);
        ResponseEntity<String> created = http.postForEntity("/", new HttpEntity<>("Hello, Boss!", headers), String.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(http.getForObject("/", String.class)).isEqualTo("Hello, Boss!");
        assertThat(http.getForObject("/greetings", String.class)).contains("Hello, World!").contains("Hello, Boss!");
    }
}
