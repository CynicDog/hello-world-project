package dev.cynicdog.hello;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;

/**
 * Reads greetings from a Kafka topic with the plain Kafka client.
 * A consumer is a loop: poll(), handle what came back, poll() again. It runs on its own
 * thread so the HTTP server stays responsive.
 */
public final class GreetingConsumer implements AutoCloseable {

    private final Consumer<String, String> consumer;
    private final String topic;
    private final AtomicReference<String> lastMessage = new AtomicReference<>();
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final Thread thread = new Thread(this::loop, "kafka-consumer");

    public GreetingConsumer(String bootstrapServers, String groupId, String topic) {
        this(new KafkaConsumer<>(properties(bootstrapServers, groupId)), topic);
    }

    GreetingConsumer(Consumer<String, String> consumer, String topic) {
        this.consumer = consumer;
        this.topic = topic;
        thread.setDaemon(true);
    }

    static Properties properties(String bootstrapServers, String groupId) {
        Properties props = new Properties();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");   // a new group starts from the first record
        return props;
    }

    /** Subscribes and starts the poll loop in the background. */
    public void start() {
        consumer.subscribe(List.of(topic));
        thread.start();
    }

    private void loop() {
        try {
            while (running.get()) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofSeconds(1))) {
                    handle(record);
                }
            }
        } catch (WakeupException e) {
            // close() woke us up: fall through and shut down
        } catch (Exception e) {
            System.out.println("WARNING: consumer loop stopped: " + e.getMessage());
        } finally {
            consumer.close();
        }
    }

    void handle(ConsumerRecord<String, String> record) {
        lastMessage.set(record.value());
        System.out.println(format(record));
    }

    static String format(ConsumerRecord<String, String> record) {
        return record.value() + "   (partition=" + record.partition() + " offset=" + record.offset() + " key=" + record.key() + ")";
    }

    /** The most recent message, or null if none has arrived yet. */
    public String lastMessage() {
        return lastMessage.get();
    }

    @Override
    public void close() {
        running.set(false);
        consumer.wakeup();                 // interrupts a blocking poll() so the loop can exit
        try {
            thread.join(Duration.ofSeconds(5));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
