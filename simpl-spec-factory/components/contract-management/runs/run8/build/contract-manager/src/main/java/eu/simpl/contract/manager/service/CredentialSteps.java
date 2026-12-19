package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.config.Neighbours;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The signing steps shared by both sides (D14, D18): the VC Issuer issues, the Signer Service signs, the wallet
 * stores. No cryptography here (REUSE-01, D17).
 */
@Component
public class CredentialSteps {

    public static final String WALLET_UNAVAILABLE = "Secure storage location unavailable";
    public static final String WALLET_FULL = "Secure storage location is full";
    public static final String WALLET_CORRUPTED = "Secure storage location is corrupted";
    public static final String VC_ISSUER_UNAVAILABLE = "VC Issuer unavailable";
    public static final String SIGNER_UNAVAILABLE = "Signer Service unavailable";
    public static final String CONNECTOR_UNAVAILABLE = "Connector unavailable";

    private final Neighbours neighbours;
    private final JsonMapper mapper;

    public CredentialSteps(Neighbours neighbours, JsonMapper mapper) {
        this.neighbours = neighbours;
        this.mapper = mapper;
    }

    /**
     * Has the VC Issuer issue a usage contract VC and the Signer Service sign it.
     *
     * @param subject credentialSubject members
     * @param mode breaker
     * @return the signed VC
     * @throws StepFailure when a neighbour fails
     */
    public JsonNode issueAndSign(Map<String, String> subject, Neighbour.Mode mode) {
        Map<String, Object> request = Map.of(
                "type", List.of("VerifiableCredential", "UsageContractCredential"), "credentialSubject", subject);
        JsonNode issued = jsonCall(
                neighbours.vcIssuer(), mode, "/credentials", mapper.writeValueAsBytes(request), VC_ISSUER_UNAVAILABLE);
        return jsonCall(neighbours.signer(), mode, "/signatures", mapper.writeValueAsBytes(issued), SIGNER_UNAVAILABLE);
    }

    /**
     * Stores a signed VC in the wallet (D19).
     *
     * @param credential the VC
     * @param mode breaker
     * @throws StepFailure with one of the three wallet messages
     */
    public void storeInWallet(JsonNode credential, Neighbour.Mode mode) {
        try {
            NeighbourResponse response = neighbours
                    .wallet()
                    .call(mode, HttpMethod.POST, "/credentials", mapper.writeValueAsBytes(credential), Map.of());
            if (!response.ok()) {
                throw new StepFailure(WALLET_CORRUPTED, null);
            }
        } catch (NeighbourFailure e) {
            throw new StepFailure(walletMessage(e), e);
        }
    }

    /**
     * Sends the decision to the connector (D13): POST /signed/{id}/true or false, no body.
     *
     * @param contractNegotiationId negotiation
     * @param accepted true for accept
     * @throws StepFailure when the connector does not answer 2xx
     */
    public void signedDecision(String contractNegotiationId, boolean accepted) {
        try {
            NeighbourResponse response = neighbours
                    .connector()
                    .call(
                            Neighbour.Mode.REQUEST,
                            HttpMethod.POST,
                            "/signed/" + contractNegotiationId + "/" + accepted,
                            null,
                            Map.of());
            if (!response.ok()) {
                throw new StepFailure(CONNECTOR_UNAVAILABLE, null);
            }
        } catch (NeighbourFailure e) {
            throw new StepFailure(CONNECTOR_UNAVAILABLE, e);
        }
    }

    static String walletMessage(NeighbourFailure e) {
        if (e.kind() != NeighbourFailure.Kind.SERVER_ERROR || e.status() == 503) {
            return WALLET_UNAVAILABLE;
        }
        return e.status() == 507 ? WALLET_FULL : WALLET_CORRUPTED;
    }

    private JsonNode jsonCall(Neighbour neighbour, Neighbour.Mode mode, String path, byte[] body, String detail) {
        try {
            NeighbourResponse response = neighbour.call(mode, HttpMethod.POST, path, body, Map.of());
            if (!response.ok()) {
                throw new StepFailure(detail, null);
            }
            JsonNode node = mapper.readTree(response.body());
            if (!node.isObject()) {
                throw new StepFailure(detail, null);
            }
            return node;
        } catch (NeighbourFailure | JacksonException e) {
            throw new StepFailure(detail, e);
        }
    }
}
