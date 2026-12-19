package eu.simpl.contract.common;

/** An outgoing call that failed in the sense of D59: a 5xx, a timeout, a connection failure, or an open breaker. */
public class NeighbourFailure extends RuntimeException {

    /** Kinds of failure. */
    public enum Kind {
        OPEN,
        TIMEOUT,
        CONNECTION,
        SERVER_ERROR
    }

    private final String neighbour;
    private final Kind kind;
    private final int status;

    public NeighbourFailure(String neighbour, Kind kind, int status, Throwable cause) {
        super(neighbour + " call failed: " + kind + (status > 0 ? " " + status : ""), cause);
        this.neighbour = neighbour;
        this.kind = kind;
        this.status = status;
    }

    public String neighbour() {
        return neighbour;
    }

    public Kind kind() {
        return kind;
    }

    public int status() {
        return status;
    }
}
