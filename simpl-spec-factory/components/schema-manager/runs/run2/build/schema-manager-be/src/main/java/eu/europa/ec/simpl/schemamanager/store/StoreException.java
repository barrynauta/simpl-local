package eu.europa.ec.simpl.schemamanager.store;

/** The store failed or could not be reached. Answered as 500 Internal Server Error (D37). */
public class StoreException extends RuntimeException {

    /**
     * @param message what failed
     * @param cause the cause
     */
    public StoreException(String message, Throwable cause) {
        super(message, cause);
    }
}
