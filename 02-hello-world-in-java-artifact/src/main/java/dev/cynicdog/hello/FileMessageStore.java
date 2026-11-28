package dev.cynicdog.hello;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * store = file: the message is the content of a text file.
 * Locally that is ./message.txt; in Docker it is a file mounted into the container.
 */
public final class FileMessageStore implements MessageStore {

    private final Path path;

    public FileMessageStore(Path path) {
        this.path = path;
    }

    @Override
    public String read() {
        try {
            return Files.readString(path).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + path.toAbsolutePath(), e);
        }
    }

    @Override
    public String location() {
        return "file " + path.toAbsolutePath().normalize();
    }
}
