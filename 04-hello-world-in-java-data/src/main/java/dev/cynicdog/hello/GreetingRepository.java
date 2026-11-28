package dev.cynicdog.hello;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Spring Data writes the SQL for us from the method name. */
public interface GreetingRepository extends JpaRepository<Greeting, Long> {

    Optional<Greeting> findTopByOrderByIdDesc();
}
