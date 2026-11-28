package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * build.gradle.kts sets the OS variable HELLO_MESSAGE for the test JVM,
 * so this test proves the whole chain: environment -> application.yaml -> bean.
 */
@SpringBootTest
class HelloApplicationTests {

    @Autowired
    HelloProperties properties;

    @Test
    void messageComesFromTheEnvironment() {
        assertThat(System.getenv("HELLO_MESSAGE")).isEqualTo("Hello, World!");
        assertThat(properties.message()).isEqualTo("Hello, World!");
    }
}
