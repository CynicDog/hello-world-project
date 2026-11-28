package dev.cynicdog.hello;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Publishes the configured message once at startup, then every {@code hello.interval}
 * (HELLO_INTERVAL, default 10s) so the consumer logs keep moving.
 * HELLO_HEARTBEAT=false keeps only the startup message.
 */
@Configuration
public class Heartbeat {

    @Bean
    ApplicationRunner publishOnStartup(GreetingPublisher publisher, HelloProperties properties) {
        return args -> publisher.publish(properties.message());
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(name = "hello.heartbeat", havingValue = "true", matchIfMissing = true)
    static class Ticker {

        private final GreetingPublisher publisher;
        private final HelloProperties properties;

        Ticker(GreetingPublisher publisher, HelloProperties properties) {
            this.publisher = publisher;
            this.properties = properties;
        }

        @Scheduled(fixedRateString = "${hello.interval}", initialDelayString = "${hello.interval}")
        void tick() {
            publisher.publish(properties.message());
        }
    }
}
