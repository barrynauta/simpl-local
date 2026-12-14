package eu.europa.ec.simpl.offboarding.store;

/** The store could not be reached or answered with an error; the API answers 503 (REG-006). */
public class StoreUnavailableException extends RuntimeException {

    public StoreUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
