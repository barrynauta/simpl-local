package eu.simpl.contract.common.client;

/** A neighbour call that failed: breaker open, timeout, connection failure or a 5xx answer (D59). */
public class NeighbourException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public enum Reason {
        BREAKER_OPEN,
        TIMEOUT,
        CONNECTION,
        SERVER_ERROR
    }

    private final String neighbour;
    private final Reason reason;
    private final int status;

    public NeighbourException(String neighbour, Reason reason, int status, Throwable cause) {
        super(neighbour + " call failed: " + reason + (status > 0 ? " " + status : ""), cause);
        this.neighbour = neighbour;
        this.reason = reason;
        this.status = status;
    }

    public String neighbour() {
        return neighbour;
    }

    public Reason reason() {
        return reason;
    }

    /** The HTTP status of a SERVER_ERROR, else 0. */
    public int status() {
        return status;
    }
}
