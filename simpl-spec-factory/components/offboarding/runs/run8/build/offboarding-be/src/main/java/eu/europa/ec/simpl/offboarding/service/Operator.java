package eu.europa.ec.simpl.offboarding.service;

/**
 * The GA operator of a call.
 *
 * @param id user id (token subject)
 * @param token the operator's bearer token, used only for the token exchange
 */
public record Operator(String id, String token) {

    @Override
    public String toString() {
        return "Operator[id=" + id + "]";
    }
}
