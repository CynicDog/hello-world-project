package dev.cynicdog.hello;

/**
 * Where the message lives. Exactly one implementation is active at a time,
 * chosen by the Spring profile (h2, file or s3). The rest of the app does not
 * know, or care, which one it is talking to.
 */
public interface MessageStore {

    /** The current message, read fresh from the store. */
    String read();

    /** A one-line, human-readable description of where it was read from. */
    String location();
}
