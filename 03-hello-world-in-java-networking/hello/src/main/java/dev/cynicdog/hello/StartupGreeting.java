package dev.cynicdog.hello;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Once the app is up, ask greeter once and log the answer, like projects 01 and 02 did. */
@Component
public class StartupGreeting implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupGreeting.class);

    private final GreeterClient greeter;

    public StartupGreeting(GreeterClient greeter) {
        this.greeter = greeter;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("{}   (asked {})", greeter.greeting(), greeter.greeterUrl());
    }
}
