package tn.tp.dev.requestservice.exception;

/** Thrown when the user is logged in but not allowed (wrong role, not the owner) -> 403. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}