package tn.tp.dev.requestservice.exception;

/** Thrown when the action conflicts with the current state (need closed, already pledged...) -> 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}