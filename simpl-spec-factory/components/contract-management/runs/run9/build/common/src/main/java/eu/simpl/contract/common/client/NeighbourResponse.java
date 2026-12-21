package eu.simpl.contract.common.client;

/** A non-5xx answer of a neighbour. */
public record NeighbourResponse(int status, String body) {

    public boolean is2xx() {
        return status >= 200 && status < 300;
    }
}
