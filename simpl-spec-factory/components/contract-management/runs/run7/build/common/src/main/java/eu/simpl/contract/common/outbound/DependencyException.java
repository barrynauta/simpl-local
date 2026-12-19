package eu.simpl.contract.common.outbound;

import eu.simpl.contract.common.web.Messages;

/** A neighbour failed: a 5xx answer, a timeout, a connection failure or an open circuit breaker (D32, D59). */
public class DependencyException extends RuntimeException {
    /** What went wrong. */
    public enum Kind {
        SERVER_ERROR,
        TIMEOUT,
        CONNECTION,
        CIRCUIT_OPEN,
        CLIENT_ERROR
    }

    private final String neighbour;
    private final Kind kind;
    private final int status;
    private final String publicDetail;

    public DependencyException(String neighbour, Kind kind, int status) {
        this(neighbour, kind, status, Messages.DEPENDENCY);
    }

    public DependencyException(String neighbour, Kind kind, int status, String publicDetail) {
        super(neighbour + " " + kind + " " + status);
        this.neighbour = neighbour;
        this.kind = kind;
        this.status = status;
        this.publicDetail = publicDetail;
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

    public String publicDetail() {
        return publicDetail;
    }

    public DependencyException withDetail(String detail) {
        return new DependencyException(neighbour, kind, status, detail);
    }
}
