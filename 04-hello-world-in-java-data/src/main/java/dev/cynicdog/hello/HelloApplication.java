package dev.cynicdog.hello;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class HelloApplication {

    private static final Logger log = LoggerFactory.getLogger(HelloApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(HelloApplication.class, args);
    }

    /** By the time this runs, Flyway has already migrated the database. */
    @Bean
    ApplicationRunner printMessage(GreetingService service) {
        return args -> log.info("{}   (latest row in PostgreSQL table GREETING)", service.latestMessage());
    }
}
