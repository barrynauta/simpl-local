package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * The signing steps shared by both sides (D14, D18): the VC Issuer issues the usage contract VC, the
 * Signer Service signs it, the wallet stores it. No cryptography is done here (REUSE-01).
 */
@Component
public class CredentialFlows {

    private final Neighbours neighbours;
    private final Json json;

    public CredentialFlows(Neighbours neighbours, Json json) {
        this.neighbours = neighbours;
        this.json = json;
    }

    /** True when a background breaker of the VC Issuer, Signer Service or wallet is open. */
    public boolean backgroundBlocked() {
        return java.util.stream.Stream.of(neighbours.vcIssuer(), neighbours.signer(), neighbours.wallet())
                .anyMatch(n -> n.breaker(CallKind.BACKGROUND).getState()
                        == io.github.resilience4j.circuitbreaker.CircuitBreaker.State.OPEN);
    }

    /** @throws StepFailure with the neighbour's detail */
    public JsonNode issueAndSign(ObjectNode credentialSubject, CallKind kind) {
        ObjectNode request = json.object();
        request.set("credentialSubject", credentialSubject);
        JsonNode issued = callForObject(neighbours.vcIssuer().name(), Details.VC_ISSUER, () -> neighbours
                .vcIssuer()
                .call(kind, HttpMethod.POST, "/credentials", json.write(request)));
        return callForObject(neighbours.signer().name(), Details.SIGNER, () -> neighbours
                .signer()
                .call(kind, HttpMethod.POST, "/signatures", json.write(issued)));
    }

    /** @throws StepFailure with the wallet message of D19 */
    public void storeInWallet(JsonNode credential, CallKind kind) {
        NeighbourResponse response;
        try {
            response = neighbours.wallet().call(kind, HttpMethod.POST, "/credentials", json.write(credential));
        } catch (NeighbourException e) {
            throw new StepFailure(Details.wallet(e), e);
        }
        if (!response.is2xx()) {
            throw new StepFailure(Details.wallet(response.status()), null);
        }
    }

    private JsonNode callForObject(String name, String detail, java.util.function.Supplier<NeighbourResponse> call) {
        NeighbourResponse response;
        try {
            response = call.get();
        } catch (NeighbourException e) {
            throw new StepFailure(detail, e);
        }
        JsonNode body = response.is2xx() ? json.read(response.body()) : null;
        if (body == null || !body.isObject()) {
            throw new StepFailure(detail, new IllegalStateException(name + " answered " + response.status()));
        }
        return body;
    }
}
