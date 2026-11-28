package dev.cynicdog.hello;

import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Receives greetings. It has no idea who produced them or when; Kafka hands it every
 * record from the partitions assigned to this consumer.
 */
@Component
public class GreetingListener {

    private static final Logger log = LoggerFactory.getLogger(GreetingListener.class);

    private final AtomicReference<String> last = new AtomicReference<>();

    @KafkaListener(topics = "${hello.topic}", groupId = "${spring.kafka.consumer.group-id}")
    void onGreeting(ConsumerRecord<String, String> record) {
        log.info("{}   (partition={} offset={} key={})",
                record.value(), record.partition(), record.offset(), record.key());
        last.set(record.value());
    }

    /** The most recent message, or null if nothing arrived yet. */
    public String last() {
        return last.get();
    }
}
