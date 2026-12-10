package eu.europa.ec.simpl.offboarding.client;

import static eu.europa.ec.simpl.offboarding.client.HttpJson.malformed;
import static eu.europa.ec.simpl.offboarding.client.HttpJson.text;

import eu.europa.ec.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.europa.ec.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Maps the Identity Provider answers; an answer that does not match the contract is a failed read. */
final class ParticipantMapper {
    private ParticipantMapper() {}

    static ParticipantInfo participant(JsonNode body, UUID requested) {
        String what = "getParticipant";
        if (body == null || !body.isObject()) {
            throw malformed(what);
        }
        ParticipantStatus status = status(text(body, "status"), what);
        List<String> roles = new ArrayList<>();
        JsonNode roleNode = body.get("participantRoles");
        if (roleNode != null && roleNode.isArray()) {
            roleNode.forEach(r -> roles.add(r.asString()));
        }
        List<ParticipantInfo.Agent> agents = new ArrayList<>();
        JsonNode agentNode = body.get("agents");
        if (agentNode != null && agentNode.isArray()) {
            for (JsonNode a : agentNode) {
                agents.add(new ParticipantInfo.Agent(
                        text(a, "tier2Fqdn"),
                        text(a, "credentialId"),
                        credentialStatus(text(a, "credentialStatus"), what)));
            }
        }
        JsonNode authority = body.get("isAuthority");
        return new ParticipantInfo(
                requested,
                text(body, "organization"),
                blankToNull(text(body, "applicantEmail")),
                authority != null && authority.asBoolean(false),
                status,
                roles,
                agents);
    }

    static ParticipantStatus status(String value, String what) {
        try {
            return ParticipantStatus.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw malformed(what);
        }
    }

    static CredentialStatus credentialStatus(String value, String what) {
        try {
            return CredentialStatus.valueOf(value);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw malformed(what);
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
