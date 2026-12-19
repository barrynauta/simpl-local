package eu.simpl.contract.common;

/**
 * The answer of a neighbour that did not fail (2xx, 3xx or 4xx).
 *
 * @param status HTTP status
 * @param body body text, may be empty
 */
public record NeighbourResponse(int status, String body) {
    public boolean ok() {
        return status >= 200 && status < 300;
    }
}
