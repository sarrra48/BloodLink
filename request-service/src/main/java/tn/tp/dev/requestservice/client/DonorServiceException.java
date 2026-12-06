package tn.tp.dev.requestservice.client;

/** donor-service answered with an error (400...) or could not be reached -> 502 for our caller. */
public class DonorServiceException extends RuntimeException {
    public DonorServiceException(String message) {
        super(message);
    }
}