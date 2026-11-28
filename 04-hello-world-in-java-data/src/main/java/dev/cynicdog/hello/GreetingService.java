package dev.cynicdog.hello;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GreetingService {

    private final GreetingRepository repository;

    public GreetingService(GreetingRepository repository) {
        this.repository = repository;
    }

    /** The most recently stored message, or an explanation if the table is empty. */
    @Transactional(readOnly = true)
    public String latestMessage() {
        return repository.findTopByOrderByIdDesc()
                .map(Greeting::getMessage)
                .orElse("No greeting stored yet. POST one to /");
    }

    @Transactional(readOnly = true)
    public List<Greeting> all() {
        return repository.findAll();
    }

    @Transactional
    public Greeting add(String message) {
        String cleaned = normalize(message);
        return repository.save(new Greeting(cleaned));
    }

    /** Trims whitespace and refuses blank messages. Pure logic, unit-tested without a database. */
    static String normalize(String message) {
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        return message.strip();
    }
}
