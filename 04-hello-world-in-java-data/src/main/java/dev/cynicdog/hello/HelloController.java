package dev.cynicdog.hello;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    private final GreetingService service;

    public HelloController(GreetingService service) {
        this.service = service;
    }

    /** GET / -> the latest message as plain text. */
    @GetMapping("/")
    public String hello() {
        return service.latestMessage();
    }

    /** GET /greetings -> every row, as JSON. */
    @GetMapping("/greetings")
    public List<Greeting> greetings() {
        return service.all();
    }

    /** POST / with a text/plain body -> stores a new greeting. */
    @PostMapping("/")
    @ResponseStatus(HttpStatus.CREATED)
    public Greeting add(@RequestBody String message) {
        return service.add(message);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badRequest(IllegalArgumentException e) {
        return e.getMessage();
    }
}
