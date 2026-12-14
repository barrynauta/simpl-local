package eu.europa.ec.simpl.offboarding.client;

/** Tokens for outgoing calls: service tokens per scope (I3 to I14) and the exchanged operator token (A12, O6). */
public interface TokenService {

    /** A client-credentials token of the Offboarding service with the one given scope. */
    String serviceToken(String scope);

    /** The operator's token exchanged for one with the Identity Provider as audience and the operator as subject. */
    String exchange(String operatorToken);
}
