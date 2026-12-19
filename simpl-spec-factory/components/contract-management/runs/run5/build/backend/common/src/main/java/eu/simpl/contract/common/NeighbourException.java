package eu.simpl.contract.common;

import java.util.List;

/** A neighbour did not answer, timed out, was cut off by its circuit breaker or answered an error (D32). */
public class NeighbourException extends ApiException {

    private final String neighbour;
    private final int status;

    public NeighbourException(String neighbour, int status, String detail, Throwable cause) {
        super(ErrorCode.INTERNAL_SERVER_ERROR, detail, List.of(), cause);
        this.neighbour = neighbour;
        this.status = status;
    }

    public String neighbour() {
        return neighbour;
    }

    /** The HTTP status the neighbour answered, or 0 when it did not answer. */
    public int status() {
        return status;
    }
}
