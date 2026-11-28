package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The user-facing service. It owns no message; it asks greeter for one. */
@RestController
public class HelloController {

    private final GreeterClient greeter;

    public HelloController(GreeterClient greeter) {
        this.greeter = greeter;
    }

    @GetMapping("/")
    public String hello() {
        return greeter.greeting();
    }

    @GetMapping("/where")
    public String where() {
        return "greeter is expected at " + greeter.greeterUrl();
    }
}
