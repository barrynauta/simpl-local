package eu.europa.ec.simpl.offboarding.service;

/** The store of the Offboarding service cannot be reached. */
public class StoreUnavailableException extends RuntimeException {
    public StoreUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
