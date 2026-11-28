package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final MessageStore store;

    public HelloController(MessageStore store) {
        this.store = store;
    }

    /** GET / -> the message. */
    @GetMapping("/")
    public String hello() {
        return store.read();
    }

    /** GET /where -> which store answered. */
    @GetMapping("/where")
    public String where() {
        return store.location();
    }
}
