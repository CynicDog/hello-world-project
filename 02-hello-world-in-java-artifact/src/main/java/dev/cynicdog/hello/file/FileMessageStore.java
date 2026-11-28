package dev.cynicdog.hello.file;

import dev.cynicdog.hello.MessageStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Profile "file": the message is the content of a text file.
 * Locally that is ./message.txt; in Docker it is a file mounted into the container.
 */
@Component
@Profile("file")
public class FileMessageStore implements MessageStore {

    private final FileProperties properties;

    public FileMessageStore(FileProperties properties) {
        this.properties = properties;
    }

    @Override
    public String read() {
        try {
            return Files.readString(properties.path()).strip();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + properties.path().toAbsolutePath(), e);
        }
    }

    @Override
    public String location() {
        return "file " + properties.path().toAbsolutePath();
    }
}
