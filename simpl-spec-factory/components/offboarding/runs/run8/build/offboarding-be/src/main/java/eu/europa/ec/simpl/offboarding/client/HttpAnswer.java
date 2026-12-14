package eu.europa.ec.simpl.offboarding.client;

/**
 * Status and body of one neighbour answer.
 *
 * @param status HTTP status
 * @param body body text, possibly empty
 */
public record HttpAnswer(int status, String body) {

    public boolean ok() {
        return status >= 200 && status < 300;
    }

    /** 502, 503 and 504 are transient and retried (C7, D133). */
    public boolean transientError() {
        return status == 502 || status == 503 || status == 504;
    }
}
