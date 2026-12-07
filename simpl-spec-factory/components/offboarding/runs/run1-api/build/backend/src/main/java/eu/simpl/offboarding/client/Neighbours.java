package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Domain.CredentialStatus;
import eu.simpl.offboarding.domain.Domain.Participant;
import eu.simpl.offboarding.domain.Domain.ParticipantAgent;
import eu.simpl.offboarding.domain.Domain.ParticipantStatus;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Calls to the Identity Provider, Catalogue, Onboarding and Users and Roles (I3 to I6, I8, I13, I14). */
@Component
public class Neighbours {
    public static final String OPERATOR_HEADER = "X-Simpl-Operator-Id";

    private final Http http;
    private final TokenService tokens;
    private final OffboardingProperties p;

    public Neighbours(Http http, TokenService tokens, OffboardingProperties p) {
        this.http = http;
        this.tokens = tokens;
        this.p = p;
    }

    /** Result of reading the participant: present, not found (404), or failed. */
    public record ParticipantRead(Participant participant, boolean notFound, boolean failed) {
    }

    public ParticipantRead readParticipant(UUID id, Duration timeout) {
        String token = tokens.serviceToken("participant:read");
        if (token == null) {
            return new ParticipantRead(null, false, true);
        }
        Http.Resp r = http.send("GET", p.idpBaseUrl() + "/participants/" + id, token, null, timeout, null);
        if (r.status() == 404) {
            return new ParticipantRead(null, true, false);
        }
        Participant participant = r.ok() ? parseParticipant(id, r.body()) : null;
        return new ParticipantRead(participant, false, participant == null);
    }

    static Participant parseParticipant(UUID id, JsonNode b) {
        if (b == null || !b.isObject()) {
            return null;
        }
        ParticipantStatus status = enumOf(ParticipantStatus.class, b.path("status").asString(null));
        if (status == null) {
            return null;
        }
        List<String> roles = new ArrayList<>();
        b.path("participantRoles").forEach(n -> roles.add(n.asString("")));
        List<ParticipantAgent> agents = new ArrayList<>();
        for (JsonNode a : b.path("agents")) {
            String fqdn = a.path("tier2Fqdn").asString(null);
            if (fqdn == null) {
                return null;
            }
            agents.add(new ParticipantAgent(fqdn.toLowerCase(Locale.ROOT), a.path("credentialId").asString(null),
                    enumOf(CredentialStatus.class, a.path("credentialStatus").asString(null))));
        }
        JsonNode auth = b.get("isAuthority");
        return new Participant(id, b.path("organization").asString(""), textOrNull(b.get("applicantEmail")),
                auth != null && auth.isBoolean() ? auth.asBoolean() : null, status, roles, agents);
    }

    /** PUT status; returns true on a 2xx answer. */
    public boolean setStatus(UUID id, ParticipantStatus status, Duration timeout) {
        String token = tokens.serviceToken("participant:offboard");
        if (token == null) {
            return false;
        }
        return http.send("PUT", p.idpBaseUrl() + "/participants/" + id + "/status", token,
                Map.of("status", status.name()), timeout, null).ok();
    }

    /** Lists the ids of the participant's credentials with one status, all pages of 100 (M3); empty on failure. */
    public Optional<List<String>> listCredentials(UUID id, CredentialStatus status, String token,
                                                 Duration timeout) {
        List<String> ids = new ArrayList<>();
        for (int page = 0; page < 1000; page++) {
            String q = (status == null ? "" : "status=" + status.name() + "&") + "pageSize=100&page=" + page;
            Http.Resp r = http.send("GET", p.idpBaseUrl() + "/participants/" + id + "/credentials?" + q, token, null,
                    timeout, null);
            if (!r.ok() || r.body() == null || !r.body().path("items").isArray()) {
                return Optional.empty();
            }
            JsonNode items = r.body().path("items");
            for (JsonNode c : items) {
                String cid = c.path("credentialId").asString(null);
                if (cid == null) {
                    return Optional.empty();
                }
                ids.add(cid);
            }
            if (items.size() < 100 || status == null) {
                return Optional.of(ids);
            }
        }
        return Optional.of(ids);
    }

    public Http.Resp patchCredential(String credentialId, CredentialStatus to, String reason, String token,
                                     Duration timeout) {
        return http.send("PATCH", p.idpBaseUrl() + "/credentials/" + credentialId, token,
                Map.of("status", to.name(), "reason", reason), timeout, null);
    }

    public Optional<CredentialStatus> credentialStatus(String credentialId, String token, Duration timeout) {
        Http.Resp r = http.send("GET", p.idpBaseUrl() + "/credentials/" + credentialId, token, null, timeout, null);
        return r.ok() && r.body() != null
                ? Optional.ofNullable(enumOf(CredentialStatus.class, r.body().path("status").asString(null)))
                : Optional.empty();
    }

    public Http.Resp catalogueSummary(UUID id, Duration timeout) {
        String token = tokens.serviceToken("resourceDescription:read");
        if (token == null) {
            return new Http.Resp(0, null, false);
        }
        return http.send("GET", p.catalogueBaseUrl() + "/participants/" + id + "/activeResourceDescriptionSummary",
                token, null, timeout, null);
    }

    /** Recorded Tier 1 user ids (D105); empty on any failed read. */
    public Optional<List<String>> tier1Users(UUID id, Duration timeout) {
        String token = tokens.serviceToken("tier1Users:read");
        if (token == null) {
            return Optional.empty();
        }
        Http.Resp r = http.send("GET", p.onboardingBaseUrl() + "/participants/" + id + "/tier1Users", token, null,
                timeout, null);
        if (!r.ok() || r.body() == null || !r.body().path("userIds").isArray()) {
            return Optional.empty();
        }
        List<String> ids = new ArrayList<>();
        for (JsonNode n : r.body().path("userIds")) {
            if (!n.isString()) {
                return Optional.empty();
            }
            ids.add(n.asString());
        }
        return Optional.of(ids);
    }

    public enum Disable { DISABLED, ALREADY_DONE, FAILED }

    /** Reads the user and writes it back whole with enabled false (M1, I13). */
    public Disable disableUser(String userId, String operatorId, Duration timeout) {
        String token = tokens.serviceToken("user:disable");
        if (token == null) {
            return Disable.FAILED;
        }
        Map<String, String> h = Map.of(OPERATOR_HEADER, operatorId);
        String url = p.usersrolesBaseUrl() + "/users/" + userId;
        Http.Resp r = http.send("GET", url, token, null, timeout, h);
        if (r.status() == 404) {
            return Disable.ALREADY_DONE;
        }
        if (!r.ok() || r.body() == null || !r.body().isObject()) {
            return Disable.FAILED;
        }
        JsonNode enabled = r.body().get("enabled");
        if (enabled != null && enabled.isBoolean() && !enabled.asBoolean()) {
            return Disable.ALREADY_DONE;
        }
        ObjectNode user = ((ObjectNode) r.body()).deepCopy();
        user.remove("password");
        user.remove("federated");
        user.put("enabled", false);
        Http.Resp put = http.send("PUT", url, token, user, timeout, h);
        if (put.status() == 404) {
            return Disable.ALREADY_DONE;
        }
        return put.ok() ? Disable.DISABLED : Disable.FAILED;
    }

    static <E extends Enum<E>> E enumOf(Class<E> type, String s) {
        if (s == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String textOrNull(JsonNode n) {
        return n != null && n.isString() && !n.asString().isBlank() ? n.asString() : null;
    }
}
