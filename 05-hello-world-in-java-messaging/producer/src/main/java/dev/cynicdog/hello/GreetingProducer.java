package dev.cynicdog.hello;

import java.util.Properties;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.serialization.StringSerializer;

/**
 * Publishes greetings to a Kafka topic with the plain Kafka client.
 * Every record has a key (this machine's hostname): records with the same key always
 * land in the same partition, which is what keeps them in order.
 */
public final class GreetingProducer implements AutoCloseable {

    private final Producer<String, String> producer;
    private final String topic;
    private final String key;

    public GreetingProducer(String bootstrapServers, String topic, String key) {
        this(new KafkaProducer<>(properties(bootstrapServers)), topic, key);
    }

    GreetingProducer(Producer<String, String> producer, String topic, String key) {
        this.producer = producer;
        this.topic = topic;
        this.key = key;
    }

    /** The settings a producer needs: where the broker is, how to turn Strings into bytes, how safe to be. */
    static Properties properties(String bootstrapServers) {
        Properties props = new Properties();
        props.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
        props.put(ProducerConfig.ACKS_CONFIG, "all");               // wait until the broker has safely stored it
        props.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, "5000");      // give up after 5 s if the broker is unreachable
        return props;
    }

    /**
     * Sends one message and waits for the broker's acknowledgement.
     * Returns where it landed: topic[partition]@offset, the record's address inside Kafka.
     */
    public RecordMetadata send(String message) throws InterruptedException, ExecutionException {
        return producer.send(new ProducerRecord<>(topic, key, message)).get();
    }

    static String describe(RecordMetadata metadata) {
        return metadata.topic() + "[" + metadata.partition() + "]@" + metadata.offset();
    }

    @Override
    public void close() {
        producer.close();
    }
}
