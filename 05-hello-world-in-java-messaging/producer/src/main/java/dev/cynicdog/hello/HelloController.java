package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final GreetingPublisher publisher;
    private final HelloProperties properties;

    public HelloController(GreetingPublisher publisher, HelloProperties properties) {
        this.publisher = publisher;
        this.properties = properties;
    }

    /** GET / -> what this producer publishes and where. */
    @GetMapping("/")
    public String info() {
        return "publishing '" + properties.message() + "' to topic '" + properties.topic() + "'";
    }

    /** POST / with a text body -> publish that text once.   curl -X POST -d 'Hello, Boss!' localhost:8080 */
    @PostMapping("/")
    public String publish(@RequestBody String message) {
        publisher.publish(message.strip());
        return "queued '" + message.strip() + "' for topic '" + properties.topic() + "'\n";
    }
}
