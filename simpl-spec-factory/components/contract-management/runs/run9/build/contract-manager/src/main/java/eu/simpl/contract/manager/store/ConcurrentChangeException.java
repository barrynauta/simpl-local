package eu.simpl.contract.manager.store;

/** The record changed between read and write (optimistic version check, D42). */
public class ConcurrentChangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConcurrentChangeException(String contractNegotiationId) {
        super("Usage contract changed concurrently: " + contractNegotiationId);
    }
}
