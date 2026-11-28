package dev.cynicdog.hello;

/** The wire format shared by both services: {"message": "..."} */
public record Greeting(String message) {
}
