package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.kafka.KafkaContainer;

class GreetingProducerTest {

    /** No broker needed: the Kafka library ships a MockProducer for exactly this. */
    @Test
    void sendsTheMessageWithTheKeyToTheTopic() throws Exception {
        assertEquals("all", GreetingProducer.properties("broker:9092").get(ProducerConfig.ACKS_CONFIG));
        MockProducer<String, String> mock = new MockProducer<>(true, null, new StringSerializer(), new StringSerializer());
        try (GreetingProducer producer = new GreetingProducer(mock, "greetings", "laptop")) {
            assertEquals("greetings[0]@0", producer.send("Hello, World!"));
            assertEquals("laptop", mock.history().get(0).key());
            assertEquals("Hello, World!", mock.history().get(0).value());
        }
    }

    /** A real broker in Docker (Testcontainers): publish, then read the record back. Skipped without Docker. */
    @Test
    void messageArrivesInTheTopic() throws Exception {
        assumeTrue(DockerClientFactory.instance().isDockerAvailable(), "Docker is not available");
        try (KafkaContainer kafka = new KafkaContainer("apache/kafka:4.4.0")) {
            kafka.start();
            try (GreetingProducer producer = new GreetingProducer(kafka.getBootstrapServers(), "greetings", "test")) {
                producer.send("Hello, World!");
            }
            Properties props = new Properties();
            props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, kafka.getBootstrapServers());
            props.put(ConsumerConfig.GROUP_ID_CONFIG, "test-reader");
            props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
            props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
            try (KafkaConsumer<String, String> reader = new KafkaConsumer<>(props)) {
                reader.subscribe(List.of("greetings"));
                ConsumerRecords<String, String> records = ConsumerRecords.empty();
                for (int i = 0; records.isEmpty() && i < 30; i++) records = reader.poll(Duration.ofSeconds(1));
                assertEquals("Hello, World!", records.iterator().next().value());
            }
        }
    }
}
