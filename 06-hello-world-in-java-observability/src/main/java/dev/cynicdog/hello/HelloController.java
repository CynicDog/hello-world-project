package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final GreetingService greetings;

    public HelloController(GreetingService greetings) {
        this.greetings = greetings;
    }

    /** GET / -> the message, fast. */
    @GetMapping("/")
    public String hello() {
        return greetings.greet();
    }

    /** GET /slow -> the message, after a random 100-500 ms pause. */
    @GetMapping("/slow")
    public String slow() {
        return greetings.greet(500);
    }
}
