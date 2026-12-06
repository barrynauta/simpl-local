package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.Types.Check;
import eu.simpl.offboarding.domain.Types.Outcome;
import eu.simpl.offboarding.observability.Json;
import java.net.URI;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * The resource description check (I8, OFFB-6): getActiveResourceDescriptionSummary with a service token of scope
 * resourceDescription:read, the same time limit and retries as an agent call; any answer other than 200 with a
 * valid body (409 for an unmapped id included) is NOT_POSSIBLE.
 */
@Component
public class CatalogueClient {

    private static final Set<String> MEMBERS = Set.of("participantId", "active", "countedAt");

    private final NeighbourHttp http;
    private final TokenService tokens;
    private final String base;

    public CatalogueClient(NeighbourHttp http, TokenService tokens, OffboardingProperties props) {
        this.http = http;
        this.tokens = tokens;
        this.base = props.catalogueBaseUrl();
    }

    public CheckOutcome check(UUID participantId, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("resourceDescription:read", deadline);
        if (token.isEmpty()) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        URI uri = URI.create(base + "/participants/" + participantId + "/activeResourceDescriptionSummary");
        NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri, token.get()), deadline, NeighbourHttp.CHECK_RETRY);
        Integer active = reply.status() == 200 ? activeCount(Json.parse(reply.body())) : null;
        if (active == null) {
            return CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
        }
        return CheckOutcome.fromCount(Check.ACTIVE_RESOURCE_DESCRIPTIONS, active);
    }

    /** The count when the body matches ActiveResourceDescriptionSummary, else null. */
    static Integer activeCount(JsonNode node) {
        if (node == null || !node.isObject() || node.size() != MEMBERS.size()) {
            return null;
        }
        for (String member : MEMBERS) {
            if (!node.has(member)) {
                return null;
            }
        }
        JsonNode active = node.get("active");
        if (!active.isIntegralNumber() || !active.canConvertToInt() || active.asInt() < 0
                || !node.get("countedAt").isString() || !node.get("participantId").isString()) {
            return null;
        }
        return active.asInt();
    }
}
