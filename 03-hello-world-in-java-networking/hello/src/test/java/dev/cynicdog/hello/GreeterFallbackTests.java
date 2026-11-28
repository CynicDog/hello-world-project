package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Real network, nobody listening: port 1 refuses the connection immediately.
 * The application must still answer, with the fallback text.
 */
@SpringBootTest(properties = "hello.greeter.url=http://localhost:1")
class GreeterFallbackTests {

    @Autowired
    GreeterClient client;

    @Test
    void fallsBackWhenGreeterIsUnreachable() {
        assertThat(client.greeting())
                .isEqualTo("Hello, nobody! (greeter unreachable at http://localhost:1)");
    }
}
