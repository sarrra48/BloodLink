package tn.tp.dev.requestservice.exception;

/** Thrown when something doesn't exist -> 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}