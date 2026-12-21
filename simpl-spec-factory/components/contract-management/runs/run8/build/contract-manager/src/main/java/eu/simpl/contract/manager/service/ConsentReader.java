package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFailure;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.manager.config.ManagerProperties;
import eu.simpl.contract.manager.config.Neighbours;
import eu.simpl.contract.manager.domain.CredentialChecks;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads the contract consent assertion live from Consent Management (D23); degrades to absent when it is down. */
@Component
public class ConsentReader {

    private static final Logger LOG = LoggerFactory.getLogger(ConsentReader.class);

    private final Neighbours neighbours;
    private final ManagerProperties properties;
    private final JsonMapper mapper;

    public ConsentReader(Neighbours neighbours, ManagerProperties properties, JsonMapper mapper) {
        this.neighbours = neighbours;
        this.properties = properties;
        this.mapper = mapper;
    }

    /**
     * Finds the consent assertion of type CONTRACT of a usage contract.
     *
     * @param contractNegotiationId usage contract
     * @return {consentAssertionId, status, manageUrl}, empty when none or unavailable
     */
    public Optional<Map<String, String>> find(String contractNegotiationId) {
        try {
            NeighbourResponse response = neighbours
                    .consent()
                    .call(
                            Neighbour.Mode.REQUEST,
                            HttpMethod.GET,
                            "/consentAssertions?contractNegotiationId="
                                    + URLEncoder.encode(contractNegotiationId, StandardCharsets.UTF_8)
                                    + "&type=CONTRACT",
                            null,
                            Map.of());
            if (response.status() == 404) {
                return Optional.empty();
            }
            if (!response.ok()) {
                LOG.atWarn().addKeyValue("status", response.status()).log("Consent Management refused the lookup");
                return Optional.empty();
            }
            return toAssertion(first(mapper.readTree(response.body())));
        } catch (NeighbourFailure | tools.jackson.core.JacksonException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", contractNegotiationId)
                    .log("Consent Management unavailable; details returned without consent assertion");
            return Optional.empty();
        }
    }

    private static JsonNode first(JsonNode node) {
        if (node == null) {
            return null;
        }
        if (node.isArray()) {
            return node.isEmpty() ? null : node.get(0);
        }
        JsonNode items = node.get("items");
        if (items != null && items.isArray()) {
            return items.isEmpty() ? null : items.get(0);
        }
        return node;
    }

    private Optional<Map<String, String>> toAssertion(JsonNode node) {
        Optional<String> id = CredentialChecks.textOf(node, "consentAssertionId");
        if (id.isEmpty()) {
            return Optional.empty();
        }
        Map<String, String> assertion = new LinkedHashMap<>();
        assertion.put("consentAssertionId", id.get());
        CredentialChecks.textOf(node, "status").ifPresent(s -> assertion.put("status", s));
        String base = properties.urls().consentUi();
        assertion.put(
                "manageUrl",
                (base.endsWith("/") ? base.substring(0, base.length() - 1) : base) + "/consentAssertions/"
                        + URLEncoder.encode(id.get(), StandardCharsets.UTF_8));
        return Optional.of(assertion);
    }
}
