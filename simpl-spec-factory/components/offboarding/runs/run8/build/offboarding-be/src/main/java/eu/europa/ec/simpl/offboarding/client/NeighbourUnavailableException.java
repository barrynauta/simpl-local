package eu.europa.ec.simpl.offboarding.client;

/** A neighbour gave no usable answer after the retries (timeout, connection error, 5xx or a refusal). */
public class NeighbourUnavailableException extends RuntimeException {

    public NeighbourUnavailableException(String message) {
        super(message);
    }

    public NeighbourUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
