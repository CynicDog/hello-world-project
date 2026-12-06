package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.MockConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.kafka.KafkaContainer;

class GreetingConsumerTest {

    /** No broker needed: the Kafka library ships a MockConsumer for exactly this. */
    @Test
    void remembersTheLastRecord() {
        assertEquals("earliest", GreetingConsumer.properties("broker:9092", "g").get(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG));
        GreetingConsumer consumer = new GreetingConsumer(new MockConsumer<>("earliest"), "greetings");
        assertNull(consumer.lastMessage());
        consumer.handle(new ConsumerRecord<>("greetings", 2, 7, "laptop", "Hello, World!"));
        assertEquals("Hello, World!", consumer.lastMessage());
    }

    /** A real broker in Docker (Testcontainers): produce one record, wait for the loop to see it. Skipped without Docker. */
    @Test
    void loopReceivesTheMessage() throws Exception {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker is not available");
        try (KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0")) {
            kafka.start();
            try (GreetingConsumer consumer = new GreetingConsumer(kafka.getBootstrapServers(), "hello-consumers", "greetings")) {
                consumer.start();
                Properties props = new Properties();
                props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
                props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
                props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
                try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
                    producer.send(new ProducerRecord<>("greetings", "test", "Hello, World!")).get();
                }
                for (int i = 0; consumer.lastMessage() == null && i < 150; i++) Thread.sleep(200);
                assertEquals("Hello, World!", consumer.lastMessage());
            }
        }
    }
}
