package eu.simpl.contract.common.outbound;

/** The answer of a neighbour that was not a failure (2xx, 3xx or 4xx). */
public record HttpAnswer(int status, String body) {
    public boolean ok() {
        return status >= 200 && status < 300;
    }
}
