package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET / answers with the configured message so you can also curl it. */
@RestController
public class HelloController {

    private final HelloProperties properties;

    public HelloController(HelloProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/")
    public String hello() {
        return properties.message();
    }
}
