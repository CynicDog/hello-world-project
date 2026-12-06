package dev.cynicdog.hello;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** HELLO_STORE=file: the message is the content of a text file (./message.txt, or a file mounted into the container). */
public record FileMessageStore(Path path) implements MessageStore {

    @Override
    public String read() {
        try {
            return Files.readString(path).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + location(), e);
        }
    }

    @Override
    public String location() {
        return "file " + path.toAbsolutePath().normalize();
    }
}
