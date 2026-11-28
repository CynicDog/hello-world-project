package dev.cynicdog.hello.greeter;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** The upstream service. Nobody outside the cluster talks to it directly. */
@RestController
public class GreeterController {

    private final GreeterProperties properties;

    public GreeterController(GreeterProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/greeting")
    public Greeting greeting() {
        return new Greeting(properties.message());
    }
}
