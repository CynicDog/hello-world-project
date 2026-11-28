package dev.cynicdog.hello;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("h2")
class JdbcMessageStoreTests {

    @Autowired
    MessageStore store;

    @Test
    void messageIsARowInTheDatabase() {
        assertThat(store.location()).contains("H2");
        assertThat(store.read()).isEqualTo("Hello, World!");
    }
}
