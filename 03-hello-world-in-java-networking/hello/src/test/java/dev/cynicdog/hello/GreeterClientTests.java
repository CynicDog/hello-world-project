package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;

/**
 * No real network: MockRestServiceServer plays the role of greeter and we check
 * that hello composes the upstream answer correctly.
 */
@RestClientTest(GreeterClient.class)
@TestPropertySource(properties = "hello.greeter.url=http://greeter:8081")
@Import(GreeterClientTests.Config.class)
class GreeterClientTests {

    @TestConfiguration
    @EnableConfigurationProperties(GreeterProperties.class)
    static class Config {
    }

    @Autowired
    GreeterClient client;

    @Autowired
    MockRestServiceServer server;

    @Test
    void relaysTheUpstreamGreeting() {
        server.expect(requestTo("http://greeter:8081/greeting"))
                .andRespond(withSuccess("{\"message\":\"Hello, World!\"}", MediaType.APPLICATION_JSON));

        assertThat(client.greeting()).isEqualTo("Hello, World!");
        server.verify();
    }
}
