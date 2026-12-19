package eu.simpl.contract.manager.client;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.NeighbourException;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.domain.Vc;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Issuing, signing, verifying and storing usage contract VCs through the VC Issuer, Signer Service and wallet. */
@Component
public class SigningClient {

    public static final String WALLET_UNAVAILABLE = "Secure storage location unavailable";
    public static final String WALLET_FULL = "Secure storage location is full";
    public static final String WALLET_CORRUPTED = "Secure storage location is corrupted";

    private final Clients clients;
    private final ObjectMapper mapper;

    public SigningClient(Clients clients, ObjectMapper mapper) {
        this.clients = clients;
        this.mapper = mapper;
    }

    /** The VC Issuer issues a usage contract VC over the credential subject (D14, D18). */
    public ObjectNode issue(ObjectNode credentialSubject) {
        ObjectNode request = mapper.createObjectNode();
        request.set("type", mapper.valueToTree(List.of("VerifiableCredential", "UsageContractCredential")));
        request.set("credentialSubject", credentialSubject);
        NeighbourResponse res = clients.vcIssuer()
                .expectSuccess(clients.vcIssuer().post(clients.vcIssuer().uri("/credentials", null), bytes(request)));
        return object(res, "vc-issuer");
    }

    /** The Signer Service adds the proof. */
    public ObjectNode sign(ObjectNode credential) {
        NeighbourResponse res = clients.signer()
                .expectSuccess(clients.signer().post(clients.signer().uri("/signatures", null), bytes(credential)));
        return object(res, "signer");
    }

    /** VALID, INVALID or INDETERMINATE from the Signer Service (D17, REUSE-01). */
    public String verify(ObjectNode credential) {
        NeighbourResponse res = clients.signer()
                .expectSuccess(
                        clients.signer().post(clients.signer().uri("/signatures/validation", null), bytes(credential)));
        return field(object(res, "signer"), "result");
    }

    /** ACTIVE, REVOKED or SUSPENDED from the VC Issuer's status lookup. */
    public String credentialStatus(String credentialId) {
        NeighbourResponse res = clients.vcIssuer()
                .expectSuccess(clients.vcIssuer()
                        .get(clients.vcIssuer().uri("/credentials/status", Map.of("id", "{id}"), credentialId)));
        return field(object(res, "vc-issuer"), "status");
    }

    /** Stores the VC in the wallet; a failure carries one of the three wallet messages of D19. */
    public void store(ObjectNode credential) {
        NeighbourResponse res;
        try {
            res = clients.wallet().post(clients.wallet().uri("/credentials", null), bytes(credential));
        } catch (NeighbourException e) {
            throw new NeighbourException("wallet", 0, WALLET_UNAVAILABLE, e);
        }
        if (!res.isSuccess()) {
            throw new NeighbourException("wallet", res.status(), walletMessage(res.status()), null);
        }
    }

    static String walletMessage(int status) {
        if (status == 503) {
            return WALLET_UNAVAILABLE;
        }
        return status == 507 ? WALLET_FULL : WALLET_CORRUPTED;
    }

    private byte[] bytes(ObjectNode node) {
        return mapper.writeValueAsBytes(node);
    }

    private static ObjectNode object(NeighbourResponse res, String neighbour) {
        ObjectNode node = Vc.parse(new String(res.body(), StandardCharsets.UTF_8));
        if (node == null) {
            throw new NeighbourException(neighbour, res.status(), ApiException.SERVER_ERROR_DETAIL, null);
        }
        return node;
    }

    private static String field(ObjectNode node, String name) {
        return node.has(name) && node.get(name).isString() ? node.get(name).stringValue() : "";
    }
}
