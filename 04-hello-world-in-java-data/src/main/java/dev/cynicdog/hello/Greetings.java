package dev.cynicdog.hello;

/** Small rules about what a greeting may look like. No database involved, so trivially testable. */
public final class Greetings {

    public static final int MAX_LENGTH = 255;   // matches VARCHAR(255) in V1__create_greeting.sql

    private Greetings() {
    }

    /** Trims the text and refuses blank or over-long input. */
    public static String normalize(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A greeting must not be blank");
        }
        String trimmed = text.strip();
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("A greeting must be at most " + MAX_LENGTH + " characters");
        }
        return trimmed;
    }
}
