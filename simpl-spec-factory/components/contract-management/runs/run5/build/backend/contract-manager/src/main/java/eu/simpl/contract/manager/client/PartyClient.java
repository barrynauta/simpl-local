package eu.simpl.contract.manager.client;

import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.config.CmProperties;
import eu.simpl.contract.manager.domain.Vc;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Calls inside a request: connector decision calls, the UI backend, the counter-party, consent and directory. */
@Component
public class PartyClient {

    /** A consent assertion of type CONTRACT read from Consent Management (D23). */
    public record ConsentAssertion(String consentAssertionId, String status) {}

    private final Clients clients;
    private final ObjectMapper mapper;
    private final CmProperties props;

    public PartyClient(Clients clients, ObjectMapper mapper, CmProperties props) {
        this.clients = clients;
        this.mapper = mapper;
        this.props = props;
    }

    /** POST {CONNECTOR_URL}/signed/{id}/true|false, no body, any 2xx is success (D13). */
    public void signed(String negotiationId, boolean accepted) {
        var connector = clients.connector();
        connector.expectSuccess(
                connector.post(connector.uri("/signed/{id}/{decision}", null, negotiationId, accepted), null));
    }

    /** The UI backend stores the presentation of the offer (D12); returns its HTTP status. */
    public int createPresentation(String negotiationId, String humanReadable, String hash) {
        ObjectNode body =
                mapper.createObjectNode().put("humanReadable", humanReadable).put("hash", hash);
        var ui = clients.uiBackend();
        return ui.post(ui.uri("/contractOffers/{id}", null, negotiationId), mapper.writeValueAsBytes(body))
                .status();
    }

    /** Sends a lifecycle message to the counter-party; anything but 2xx is a failure (D22). */
    public void sendLifecycleMessage(String negotiationId, ObjectNode message) {
        var party = clients.counterparty();
        party.expectSuccess(party.post(
                party.uri("/usageContracts/{id}/lifecycleMessages", null, negotiationId),
                mapper.writeValueAsBytes(message)));
    }

    /** The contract consent assertion, read live; empty when none exists (D23). */
    public Optional<ConsentAssertion> consentAssertion(String negotiationId) {
        var consent = clients.consent();
        NeighbourResponse res = consent.get(consent.uri(
                "/consentAssertions", Map.of("contractNegotiationId", "{id}", "type", "CONTRACT"), negotiationId));
        if (res.status() == 404) {
            return Optional.empty();
        }
        consent.expectSuccess(res);
        JsonNode node = mapper.readTree(res.body());
        if (node.has("items")) {
            node = node.get("items");
        }
        if (node.isArray()) {
            node = node.isEmpty() ? null : node.get(0);
        }
        if (node == null || !node.has("consentAssertionId")) {
            return Optional.empty();
        }
        return Optional.of(new ConsentAssertion(
                node.get("consentAssertionId").asString(),
                node.has("status") ? node.get("status").asString() : null));
    }

    public String manageUrl(String consentAssertionId) {
        return props.consentUiUrl() + "/consentAssertions/" + consentAssertionId;
    }

    /** The participant's email from the participant directory, empty when it has none (D20). */
    public Optional<String> participantEmail(String participantId) {
        var directory = clients.participants();
        NeighbourResponse res = directory.get(directory.uri("/participants/{id}", null, participantId));
        if (res.status() == 404) {
            return Optional.empty();
        }
        directory.expectSuccess(res);
        ObjectNode node = Vc.parse(new String(res.body(), StandardCharsets.UTF_8));
        if (node == null || !node.has("email") || !node.get("email").isString()) {
            return Optional.empty();
        }
        String email = node.get("email").stringValue();
        return email.isBlank() ? Optional.empty() : Optional.of(email);
    }
}
