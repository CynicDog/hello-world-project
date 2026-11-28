package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Properties;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

/** Starts a real broker in Docker, produces one record, and waits for the loop to see it. Skipped without Docker. */
@Testcontainers(disabledWithoutDocker = true)
class GreetingConsumerKafkaTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0");

    @Test
    void loopReceivesTheMessage() throws Exception {
        try (GreetingConsumer consumer = new GreetingConsumer(kafka.getBootstrapServers(), "hello-consumers", "greetings")) {
            consumer.start();

            Properties props = new Properties();
            props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
            props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
                producer.send(new ProducerRecord<>("greetings", "test", "Hello, World!")).get();
            }

            long deadline = System.currentTimeMillis() + 30_000;
            while (consumer.lastMessage() == null && System.currentTimeMillis() < deadline) {
                Thread.sleep(200);
            }
            assertEquals("Hello, World!", consumer.lastMessage());
        }
    }
}
