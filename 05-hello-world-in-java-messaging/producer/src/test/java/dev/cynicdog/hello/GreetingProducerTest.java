package dev.cynicdog.hello;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Properties;
import org.apache.kafka.clients.producer.MockProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;

/** No broker needed: the Kafka library ships a MockProducer for exactly this. */
class GreetingProducerTest {

    @Test
    void producerSettingsAreSafe() {
        Properties props = GreetingProducer.properties("broker:9092");

        assertEquals("broker:9092", props.get(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG));
        assertEquals("all", props.get(ProducerConfig.ACKS_CONFIG));
        assertEquals(StringSerializer.class.getName(), props.get(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG));
        assertEquals(StringSerializer.class.getName(), props.get(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG));
    }

    @Test
    void sendsTheMessageWithTheKeyToTheTopic() throws Exception {
        MockProducer<String, String> mock = new MockProducer<>(true, null, new StringSerializer(), new StringSerializer());
        try (GreetingProducer producer = new GreetingProducer(mock, "greetings", "laptop")) {

            String where = GreetingProducer.describe(producer.send("Hello, World!"));

            assertEquals(1, mock.history().size());
            assertEquals("greetings", mock.history().get(0).topic());
            assertEquals("laptop", mock.history().get(0).key());
            assertEquals("Hello, World!", mock.history().get(0).value());
            assertEquals("greetings[0]@0", where);
        }
    }
}
