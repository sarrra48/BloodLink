package tn.tp.dev.requestservice.exception;

import org.springframework.http.HttpStatus;

/** One exception for every error: throw new ApiException(HttpStatus.NOT_FOUND, "Need 5 not found"). */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
