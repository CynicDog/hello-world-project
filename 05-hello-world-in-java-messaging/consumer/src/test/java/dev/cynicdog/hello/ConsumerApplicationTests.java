package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts a Kafka broker inside the test JVM, publishes one record with a KafkaTemplate
 * and waits until the listener has received it.
 */
@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = "greetings")
class ConsumerApplicationTests {

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    GreetingListener listener;

    @Autowired
    HelloController controller;

    @Test
    void listenerReceivesTheGreeting() {
        assertThat(controller.last()).isEqualTo("nothing yet");

        kafka.send("greetings", "test-key", "Hello, World!");

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(listener.last()).isEqualTo("Hello, World!"));
        assertThat(controller.last()).isEqualTo("Hello, World!");
    }
}
