package dev.cynicdog.hello;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.concurrent.CompletableFuture;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

/**
 * Publishes greetings to the topic. It does not know whether anyone is listening,
 * how many consumers there are, or when they will read the message. That is the point.
 */
@Component
public class GreetingPublisher {

    private static final Logger log = LoggerFactory.getLogger(GreetingPublisher.class);

    private final KafkaTemplate<String, String> kafka;
    private final HelloProperties properties;
    private final String key;

    public GreetingPublisher(KafkaTemplate<String, String> kafka, HelloProperties properties) {
        this.kafka = kafka;
        this.properties = properties;
        this.key = hostname();
    }

    /** Sends a message and logs where Kafka stored it (topic / partition / offset) once acknowledged. */
    public CompletableFuture<SendResult<String, String>> publish(String message) {
        // The key is the producer's hostname: records with the same key always land on the
        // same partition, so with several producers you can see partitions being chosen.
        return kafka.send(properties.topic(), key, message).whenComplete((result, failure) -> {
            if (failure != null) {
                log.error("Could not publish '{}'", message, failure);
            } else {
                var meta = result.getRecordMetadata();
                log.info("published '{}'   (topic={} partition={} offset={} key={})",
                        message, meta.topic(), meta.partition(), meta.offset(), key);
            }
        });
    }

    private static String hostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "unknown-host";
        }
    }
}
