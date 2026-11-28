package dev.cynicdog.hello.greeter;

/** The wire format shared by both services: {"message": "..."} */
public record Greeting(String message) {
}
