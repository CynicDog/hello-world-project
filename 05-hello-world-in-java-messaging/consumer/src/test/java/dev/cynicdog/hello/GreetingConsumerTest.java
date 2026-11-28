package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.MockConsumer;
import org.junit.jupiter.api.Test;

/** No broker needed: the Kafka library ships a MockConsumer for exactly this. */
class GreetingConsumerTest {

    @Test
    void consumerSettingsJoinTheGroupFromTheBeginning() {
        Properties props = GreetingConsumer.properties("broker:9092", "hello-consumers");

        assertEquals("broker:9092", props.get(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG));
        assertEquals("hello-consumers", props.get(ConsumerConfig.GROUP_ID_CONFIG));
        assertEquals("earliest", props.get(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG));
    }

    @Test
    void remembersAndFormatsTheLastRecord() {
        MockConsumer<String, String> mock = new MockConsumer<>("earliest");
        GreetingConsumer consumer = new GreetingConsumer(mock, "greetings");
        assertNull(consumer.lastMessage());

        ConsumerRecord<String, String> record = new ConsumerRecord<>("greetings", 2, 7, "laptop", "Hello, World!");
        consumer.handle(record);

        assertEquals("Hello, World!", consumer.lastMessage());
        assertEquals("Hello, World!   (partition=2 offset=7 key=laptop)", GreetingConsumer.format(record));
    }
}
