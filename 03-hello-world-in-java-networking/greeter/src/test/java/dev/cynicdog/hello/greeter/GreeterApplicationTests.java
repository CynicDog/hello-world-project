package dev.cynicdog.hello.greeter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

/** Starts the real HTTP server on a random port and calls it over the network. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
class GreeterApplicationTests {

    @LocalServerPort
    int port;

    @Test
    void greetingEndpointAnswersWithJson() {
        Greeting greeting = RestClient.create("http://localhost:" + port)
                .get().uri("/greeting")
                .retrieve()
                .body(Greeting.class);

        assertThat(greeting.message()).isEqualTo("Hello, World!");
    }
}
