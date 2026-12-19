package eu.simpl.contract.common;

/** Status and raw body of a neighbour's answer. */
public record NeighbourResponse(int status, byte[] body) {

    public boolean isSuccess() {
        return status >= 200 && status < 300;
    }
}
