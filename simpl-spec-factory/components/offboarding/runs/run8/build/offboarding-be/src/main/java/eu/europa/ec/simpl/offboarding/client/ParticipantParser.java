package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Participant;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Reads the participant answer of the Identity Provider and checks it against the decided schema (OWA-API10). */
final class ParticipantParser {

    private static final Set<String> ROLES = Set.of("PROVIDER", "CONSUMER");
    private static final int MAX_AGENTS = 100;

    private ParticipantParser() {}

    static Participant parse(JsonNode node, UUID expectedId) {
        if (!JsonAnswers.uuid(node.get("id"))
                || !expectedId.toString().equals(node.get("id").asString())) {
            throw new NeighbourUnavailableException("The participant answer has another id");
        }
        ParticipantStatus status = status(JsonAnswers.text(node, "status"));
        JsonNode authority = node.get("isAuthority");
        return new Participant(
                expectedId,
                JsonAnswers.text(node, "organization"),
                JsonAnswers.text(node, "applicantEmail"),
                authority != null && authority.isBoolean() && authority.asBoolean(),
                status,
                roles(node.get("participantRoles")),
                agents(node.get("agents")));
    }

    static ParticipantStatus status(String value) {
        try {
            return ParticipantStatus.valueOf(String.valueOf(value));
        } catch (IllegalArgumentException e) {
            throw new NeighbourUnavailableException("The participant has no valid status", e);
        }
    }

    /** participantRoles is always present (m8); a missing or empty list counts as both roles, so both checks run. */
    private static List<String> roles(JsonNode node) {
        List<String> roles = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode role : node) {
                if (role.isString() && ROLES.contains(role.asString()) && !roles.contains(role.asString())) {
                    roles.add(role.asString());
                }
            }
        }
        return roles.isEmpty() ? List.of("PROVIDER", "CONSUMER") : List.copyOf(roles);
    }

    private static List<Participant.Agent> agents(JsonNode node) {
        if (node == null || node.isNull()) {
            return List.of();
        }
        if (!node.isArray() || node.size() > MAX_AGENTS) {
            throw new NeighbourUnavailableException("The agent list is not valid");
        }
        List<Participant.Agent> agents = new ArrayList<>();
        for (JsonNode agent : node) {
            String fqdn = JsonAnswers.text(agent, "tier2Fqdn");
            if (fqdn == null || fqdn.isBlank()) {
                throw new NeighbourUnavailableException("An agent has no tier2Fqdn");
            }
            agents.add(new Participant.Agent(
                    fqdn, JsonAnswers.text(agent, "credentialId"), JsonAnswers.text(agent, "credentialStatus")));
        }
        return List.copyOf(agents);
    }
}
