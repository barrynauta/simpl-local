package eu.europa.ec.simpl.offboarding.service;

/** A call to a neighbour that did not answer as expected. */
public class NeighbourException extends RuntimeException {
    /** What kind of failure. */
    public enum Kind {
        /** Timeout, connection failure, 502, 503 or 504: retried. */
        TRANSIENT,
        /** Any other answer or a malformed body: not retried. */
        PERMANENT,
        /** 404. */
        NOT_FOUND,
        /** 409. */
        CONFLICT
    }

    private final Kind kind;
    private final int status;

    public NeighbourException(Kind kind, int status, String message) {
        super(message);
        this.kind = kind;
        this.status = status;
    }

    public NeighbourException(Kind kind, int status, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.status = status;
    }

    public Kind kind() {
        return kind;
    }

    public int status() {
        return status;
    }

    public static NeighbourException forStatus(int status, String what) {
        Kind kind;
        if (status == 502 || status == 503 || status == 504) {
            kind = Kind.TRANSIENT;
        } else if (status == 404) {
            kind = Kind.NOT_FOUND;
        } else if (status == 409) {
            kind = Kind.CONFLICT;
        } else {
            kind = Kind.PERMANENT;
        }
        return new NeighbourException(kind, status, what + " answered " + status);
    }
}
