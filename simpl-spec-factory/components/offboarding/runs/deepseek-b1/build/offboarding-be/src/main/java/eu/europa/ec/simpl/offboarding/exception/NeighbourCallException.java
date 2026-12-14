package eu.europa.ec.simpl.offboarding.exception;

/**
 * A neighbour call that failed after its retries. status 0 means a timeout or connection failure;
 * otherwise the HTTP status the neighbour answered.
 */
public class NeighbourCallException extends RuntimeException {

    private final int status;

    public NeighbourCallException(int status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public int status() {
        return status;
    }

    public boolean notFound() {
        return status == 404;
    }

    public boolean unavailable() {
        return status == 0 || status == 502 || status == 503 || status == 504;
    }
}
