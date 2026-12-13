package eu.europa.ec.simpl.schemamanager.domain;

/** The store (Fuseki) did not answer or failed; the API answers 503. */
public class StoreUnavailableException extends ProblemException {

    public StoreUnavailableException(Throwable cause) {
        super(
                ProblemType.SERVICE_UNAVAILABLE,
                "The schema store is not available. Please try again later.",
                java.util.List.of(),
                cause);
    }
}
