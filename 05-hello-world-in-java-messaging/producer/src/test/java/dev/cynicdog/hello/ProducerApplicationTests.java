package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;

/**
 * Starts a real Kafka broker inside the test JVM, boots the producer against it and
 * checks that "Hello, World!" really arrived on the topic.
 */
@SpringBootTest
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 3, topics = "greetings")
class ProducerApplicationTests {

    @Autowired
    EmbeddedKafkaBroker broker;

    @Test
    void startupMessageLandsOnTheTopic() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "test-group", true);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");

        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, "greetings");

            var record = KafkaTestUtils.getSingleRecord(consumer, "greetings", Duration.ofSeconds(30));

            assertThat(record.value()).isEqualTo("Hello, World!");
            assertThat(record.key()).isNotBlank();
        }
    }
}
