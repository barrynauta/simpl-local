package eu.simpl.offboarding.client;

import eu.simpl.offboarding.client.Http.Reply;
import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Model.Agent;
import eu.simpl.offboarding.domain.Model.Participant;
import eu.simpl.offboarding.domain.Model.ParticipantStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Calls to the Identity Provider (I3 to I6), Onboarding (I14) and Users and Roles (I13). */
@Component
public class Neighbours {
    public static final int PAGE_SIZE = 100;
    private final Http http;
    private final Tokens tokens;
    private final OffboardingProperties props;

    public Neighbours(Http http, Tokens tokens, OffboardingProperties props) {
        this.http = http;
        this.tokens = tokens;
        this.props = props;
    }

    /** A participant read: null body means 404. Any other failure throws NoAnswer. */
    public Participant getParticipant(String id, Duration timeout) {
        Reply r = http.send("GET", props.idpBaseUrl() + "/participants/" + id, tokens.service("participant:read"),
                null, timeout, Map.of());
        if (r.status() == 404) {
            return null;
        }
        if (r.status() != 200 || r.body() == null || !r.body().isObject()) {
            throw new Http.NoAnswer("Identity Provider answered " + r.status() + " on the participant read", null);
        }
        return participant(r.body());
    }

    static Participant participant(JsonNode b) {
        List<String> roles = new ArrayList<>();
        b.path("participantRoles").forEach(n -> roles.add(n.asString()));
        List<Agent> agents = new ArrayList<>();
        b.path("agents").forEach(a -> agents.add(new Agent(a.path("tier2Fqdn").asString(null),
                a.path("credentialId").asString(null), a.path("credentialStatus").asString(null))));
        ParticipantStatus status;
        try {
            status = ParticipantStatus.valueOf(b.path("status").asString("ACTIVE"));
        } catch (IllegalArgumentException e) {
            throw new Http.NoAnswer("Unknown participant status", e);
        }
        String email = b.path("applicantEmail").asString(null);
        return new Participant(b.path("id").asString(null), b.path("organization").asString(""),
                email == null || email.isBlank() ? null : email, b.path("isAuthority").asBoolean(false), status,
                roles, agents);
    }

    public Reply putStatus(String id, ParticipantStatus status, Duration timeout) {
        return http.send("PUT", props.idpBaseUrl() + "/participants/" + id + "/status",
                tokens.service("participant:offboard"), Map.of("status", status.name()), timeout, Map.of());
    }

    /** All credentials of one status, page by page until a page comes back short (M3). Null on failure. */
    public List<String> credentialIds(String id, String status, String token, Duration timeout) {
        List<String> ids = new ArrayList<>();
        for (int page = 0; page < 1000; page++) {
            Reply r = http.send("GET", props.idpBaseUrl() + "/participants/" + id + "/credentials?status=" + status
                    + "&page=" + page + "&pageSize=" + PAGE_SIZE, token, null, timeout, Map.of());
            if (r.status() == 404 && page == 0) {
                return ids;
            }
            if (r.status() != 200 || r.body() == null) {
                return null;
            }
            JsonNode items = r.body().path("items");
            items.forEach(c -> ids.add(c.path("credentialId").asString()));
            if (items.size() < PAGE_SIZE) {
                return ids;
            }
        }
        return ids;
    }

    /** The current status of a credential, or null when it cannot be read. */
    public String credentialStatus(String credentialId, String token, Duration timeout) {
        Reply r = http.send("GET", props.idpBaseUrl() + "/credentials/" + credentialId, token, null, timeout,
                Map.of());
        return r.status() == 200 && r.body() != null ? r.body().path("status").asString(null) : null;
    }

    public Reply patchCredential(String credentialId, String status, String reason, String token,
                                 Duration timeout) {
        return http.send("PATCH", props.idpBaseUrl() + "/credentials/" + credentialId, token,
                Map.of("status", status, "reason", reason), timeout, Map.of());
    }

    /** The Tier 1 user ids Onboarding recorded (D105), or null for a failed read. */
    public List<String> tier1Users(String participantId, Duration timeout) {
        Reply r = http.send("GET", props.onboardingBaseUrl() + "/participants/" + participantId + "/tier1Users",
                tokens.service("tier1Users:read"), null, timeout, Map.of());
        if (r.status() != 200 || r.body() == null || !r.body().path("userIds").isArray()) {
            return null;
        }
        List<String> ids = new ArrayList<>();
        for (JsonNode n : r.body().path("userIds")) {
            if (!n.isString()) {
                return null;
            }
            if (!ids.contains(n.asString())) {
                ids.add(n.asString());
            }
        }
        return ids;
    }

    public Reply getUser(String userId, String operatorId, Duration timeout) {
        return http.send("GET", props.usersrolesBaseUrl() + "/users/" + userId, tokens.service("user:disable"),
                null, timeout, Map.of("X-Simpl-Operator-Id", operatorId));
    }

    public Reply putUser(String userId, JsonNode user, String operatorId, Duration timeout) {
        return http.send("PUT", props.usersrolesBaseUrl() + "/users/" + userId, tokens.service("user:disable"),
                user, timeout, Map.of("X-Simpl-Operator-Id", operatorId));
    }

    public Reply catalogueSummary(String participantId, Duration timeout) {
        return http.send("GET", props.catalogueBaseUrl() + "/participants/" + participantId
                + "/activeResourceDescriptionSummary", tokens.service("resourceDescription:read"), null, timeout,
                Map.of());
    }
}
