package dev.cynicdog.hello;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final GreetingListener listener;

    public HelloController(GreetingListener listener) {
        this.listener = listener;
    }

    /** GET / -> the last greeting this consumer received. */
    @GetMapping("/")
    public String last() {
        String last = listener.last();
        return last == null ? "nothing yet" : last;
    }
}
