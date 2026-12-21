package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.CallKind;
import eu.simpl.contract.common.client.NeighbourException;
import eu.simpl.contract.common.client.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerSettings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Reads the contract consent assertion live from Consent Management (D23); a failure degrades the details. */
@Component
public class ConsentLookup {

    private static final Logger LOG = LoggerFactory.getLogger(ConsentLookup.class);

    private final Neighbours neighbours;
    private final Json json;
    private final ManagerSettings settings;

    public ConsentLookup(Neighbours neighbours, Json json, ManagerSettings settings) {
        this.neighbours = neighbours;
        this.json = json;
        this.settings = settings;
    }

    /** The consent assertion of D23. */
    public record ConsentAssertion(String consentAssertionId, String status, String manageUrl) {}

    public Optional<ConsentAssertion> find(String contractNegotiationId) {
        NeighbourResponse response;
        try {
            response = neighbours
                    .consent()
                    .call(
                            CallKind.REQUEST,
                            HttpMethod.GET,
                            "/consentAssertions?contractNegotiationId={id}&type=CONTRACT",
                            null,
                            contractNegotiationId);
        } catch (NeighbourException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Consent Management unavailable; details returned without consent assertion");
            return Optional.empty();
        }
        if (!response.is2xx()) {
            return Optional.empty();
        }
        return first(json.read(response.body())).map(this::toAssertion);
    }

    static Optional<JsonNode> first(JsonNode body) {
        if (body == null) {
            return Optional.empty();
        }
        JsonNode list = body.isArray() ? body : body.get("items");
        if (list != null && list.isArray()) {
            return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
        }
        return body.isObject() && body.has("consentAssertionId") ? Optional.of(body) : Optional.empty();
    }

    private ConsentAssertion toAssertion(JsonNode node) {
        String id = CredentialChecks.text(node, "consentAssertionId");
        if (id == null) {
            return null;
        }
        String url = settings.consentUiUrl() + "/consentAssertions/" + id;
        return new ConsentAssertion(id, CredentialChecks.text(node, "status"), url);
    }
}
