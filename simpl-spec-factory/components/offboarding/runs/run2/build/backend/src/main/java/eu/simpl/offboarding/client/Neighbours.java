package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Types.Agent;
import eu.simpl.offboarding.domain.Types.Credential;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.Participant;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.store.Json;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Calls to the neighbours on the governance authority agent: Identity Provider (I3 to I6), Catalogue (I8),
 * Onboarding (I14) and Users and Roles (I13). Tokens as ARCHITECTURE.md section 6.
 */
@Component
public class Neighbours {

    public static final String SCOPE_PARTICIPANT_READ = "participant:read";
    public static final String SCOPE_PARTICIPANT_OFFBOARD = "participant:offboard";
    public static final String SCOPE_RESOURCE_READ = "resourceDescription:read";
    public static final String SCOPE_USER_DISABLE = "user:disable";
    public static final String SCOPE_TIER1_USERS = "tier1Users:read";
    public static final String OPERATOR_HEADER = "X-Simpl-Operator-Id";
    private static final int PAGE_SIZE = 100;

    /** Result of a participant read. */
    public sealed interface ParticipantRead permits Found, NotFound, Unavailable {
    }

    public record Found(Participant participant) implements ParticipantRead {
    }

    public record NotFound() implements ParticipantRead {
    }

    public record Unavailable(String why) implements ParticipantRead {
    }

    /** A neighbour call failed. */
    public static class NeighbourException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public NeighbourException(String message) {
            super(message);
        }
    }

    /** Result of a user read in Users and Roles. */
    public sealed interface UserRead permits UserFound, UserGone, UserFailed {
    }

    public record UserFound(ObjectNode user) implements UserRead {
    }

    public record UserGone() implements UserRead {
    }

    public record UserFailed() implements UserRead {
    }

    private final HttpJson http;
    private final TokenService tokens;
    private final OffboardingProperties props;

    public Neighbours(HttpJson http, TokenService tokens, OffboardingProperties props) {
        this.http = http;
        this.tokens = tokens;
        this.props = props;
    }

    // ------------------------------------------------------------------ Identity Provider

    /** getParticipant with a service token of scope participant:read (I3). */
    public ParticipantRead readParticipant(UUID participantId) {
        String token;
        try {
            token = tokens.serviceToken(SCOPE_PARTICIPANT_READ);
        } catch (TokenService.TokenUnavailableException e) {
            return new Unavailable("token");
        }
        String url = props.idpBaseUrl() + "/participants/" + participantId;
        Calls.Outcome<HttpJson.Answer> outcome = Calls.withRetry(() -> {
            HttpJson.Answer a = http.get(url, token, null);
            return a.ok() || a.status() == 404 ? new Calls.Ok<>(a) : HttpJson.failure(a);
        }, props.retryWaits(), null, Calls.REAL_SLEEP);
        if (!(outcome instanceof Calls.Ok<HttpJson.Answer>(HttpJson.Answer a))) {
            return new Unavailable("participant read failed");
        }
        if (a.status() == 404) {
            return new NotFound();
        }
        try {
            return new Found(parseParticipant(Json.read(a.body()), participantId));
        } catch (RuntimeException e) {
            return new Unavailable("participant answer not valid");
        }
    }

    static Participant parseParticipant(JsonNode n, UUID expectedId) {
        String statusText = n.path("status").asString(null);
        if (statusText == null) {
            throw new IllegalArgumentException("status missing");
        }
        ParticipantStatus status = ParticipantStatus.valueOf(statusText);
        Set<ParticipantRole> roles = EnumSet.noneOf(ParticipantRole.class);
        for (JsonNode r : n.path("participantRoles")) {
            roles.add(ParticipantRole.valueOf(r.asString()));
        }
        if (roles.isEmpty()) {
            roles = EnumSet.allOf(ParticipantRole.class);
        }
        List<Agent> agents = new ArrayList<>();
        for (JsonNode ag : n.path("agents")) {
            String cs = ag.path("credentialStatus").asString(null);
            agents.add(new Agent(ag.path("tier2Fqdn").asString(null), ag.path("credentialId").asString(null),
                    cs == null ? null : CredentialStatus.valueOf(cs)));
        }
        JsonNode email = n.get("applicantEmail");
        return new Participant(expectedId, n.path("organization").asString(""),
                email == null || email.isNull() || email.asString().isBlank() ? null : email.asString(),
                n.path("isAuthority").asBoolean(false), status, roles, List.copyOf(agents));
    }

    /** updateParticipantStatus with a service token of scope participant:offboard (I4). */
    public boolean setStatus(UUID participantId, ParticipantStatus status) {
        String token = tokens.serviceToken(SCOPE_PARTICIPANT_OFFBOARD);
        HttpJson.Answer a = http.send("PUT", props.idpBaseUrl() + "/participants/" + participantId + "/status", token,
                Json.write(Map.of("status", status.name())), null);
        return a.ok();
    }

    /** Every credential of a status, pageSize 100 until a page comes back short (I5, M3). */
    public List<Credential> listCredentials(UUID participantId, CredentialStatus status, String token) {
        List<Credential> all = new ArrayList<>();
        for (int page = 0; page < 10_000; page++) {
            String url = props.idpBaseUrl() + "/participants/" + participantId + "/credentials?status=" + status
                    + "&page=" + page + "&pageSize=" + PAGE_SIZE;
            HttpJson.Answer a = http.get(url, token, null);
            if (!a.ok()) {
                throw new NeighbourException("credential list answered " + a.status());
            }
            JsonNode items = Json.read(a.body()).path("items");
            if (!items.isArray()) {
                throw new NeighbourException("credential list without items");
            }
            for (JsonNode item : items) {
                String id = item.path("credentialId").asString(null);
                if (id == null) {
                    throw new NeighbourException("credential without id");
                }
                String st = item.path("status").asString(null);
                all.add(new Credential(id, st == null ? status : CredentialStatus.valueOf(st)));
            }
            if (items.size() < PAGE_SIZE) {
                return all;
            }
        }
        return all;
    }

    /** Whether any credential list (VALID, SUSPENDED, REVOKED, EXPIRED) has an item (A18, A40). */
    public boolean heldAnyCredential(UUID participantId, String token) {
        for (CredentialStatus s : List.of(CredentialStatus.VALID, CredentialStatus.SUSPENDED,
                CredentialStatus.REVOKED, CredentialStatus.EXPIRED)) {
            String url = props.idpBaseUrl() + "/participants/" + participantId + "/credentials?status=" + s
                    + "&page=0&pageSize=" + PAGE_SIZE;
            HttpJson.Answer a = http.get(url, token, null);
            if (!a.ok()) {
                throw new NeighbourException("credential list answered " + a.status());
            }
            JsonNode items = Json.read(a.body()).path("items");
            if (!items.isArray()) {
                throw new NeighbourException("credential list without items");
            }
            if (!items.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The status of one credential, read just before its revocation (A25); empty when it cannot be read. */
    public Optional<CredentialStatus> credentialStatus(String credentialId, String token) {
        HttpJson.Answer a = http.get(props.idpBaseUrl() + "/credentials/" + encodePath(credentialId), token, null);
        if (!a.ok()) {
            return Optional.empty();
        }
        try {
            String st = Json.read(a.body()).path("status").asString(null);
            return st == null ? Optional.empty() : Optional.of(CredentialStatus.valueOf(st));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    /** updateCredential with the reason the published body requires (I6, M3). */
    public boolean patchCredential(String credentialId, CredentialStatus status, String reason, String token) {
        HttpJson.Answer a = http.send("PATCH", props.idpBaseUrl() + "/credentials/" + encodePath(credentialId), token,
                Json.write(Map.of("status", status.name(), "reason", reason)), null);
        return a.ok();
    }

    // ------------------------------------------------------------------ Catalogue

    /** The active resource description count, or null when the check could not be performed (I8, C5). */
    public Integer activeResourceDescriptions(UUID participantId, Instant deadline) {
        String token;
        try {
            token = tokens.serviceToken(SCOPE_RESOURCE_READ);
        } catch (TokenService.TokenUnavailableException e) {
            return null;
        }
        String url = props.catalogueBaseUrl() + "/participants/" + participantId + "/activeResourceDescriptionSummary";
        Calls.Outcome<Integer> outcome = Calls.withRetry(() -> {
            HttpJson.Answer a = http.get(url, token, null);
            if (!a.ok()) {
                return HttpJson.failure(a);
            }
            Integer count = BodyRules.resourceSummary(a.body(), participantId);
            return count == null ? new Calls.Permanent<>("invalid body") : new Calls.Ok<>(count);
        }, props.retryWaits(), deadline, Calls.REAL_SLEEP);
        return outcome instanceof Calls.Ok<Integer>(Integer v) ? v : null;
    }

    // ------------------------------------------------------------------ Onboarding

    /** The Tier 1 user ids Onboarding recorded for the participant (I14, D105). */
    public List<String> tier1Users(UUID participantId) {
        String token = tokens.serviceToken(SCOPE_TIER1_USERS);
        HttpJson.Answer a = http.get(props.onboardingBaseUrl() + "/participants/" + participantId + "/tier1Users",
                token, null);
        if (!a.ok()) {
            throw new NeighbourException("tier1Users answered " + a.status());
        }
        List<String> ids = BodyRules.tier1Users(a.body());
        if (ids == null) {
            throw new NeighbourException("tier1Users answer not valid");
        }
        return ids;
    }

    // ------------------------------------------------------------------ Users and Roles

    public UserRead getUser(String userId, String operatorId) {
        String token = tokens.serviceToken(SCOPE_USER_DISABLE);
        HttpJson.Answer a = http.get(props.usersrolesBaseUrl() + "/users/" + encodePath(userId), token,
                Map.of(OPERATOR_HEADER, operatorId));
        if (a.status() == 404) {
            return new UserGone();
        }
        if (!a.ok()) {
            return new UserFailed();
        }
        try {
            JsonNode n = Json.read(a.body());
            return n instanceof ObjectNode o ? new UserFound(o) : new UserFailed();
        } catch (RuntimeException e) {
            return new UserFailed();
        }
    }

    /** updateUserById with the user as read and enabled false (M1, A27). */
    public boolean putUser(String userId, ObjectNode user, String operatorId) {
        String token = tokens.serviceToken(SCOPE_USER_DISABLE);
        HttpJson.Answer a = http.send("PUT", props.usersrolesBaseUrl() + "/users/" + encodePath(userId), token,
                Json.write(user), Map.of(OPERATOR_HEADER, operatorId));
        return a.status() == 200 || a.status() == 204;
    }

    static String encodePath(String segment) {
        return java.net.URLEncoder.encode(segment, java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20");
    }

    /** Validation of neighbour answers (C5). */
    public static final class BodyRules {
        private BodyRules() {
        }

        /** activeResourceDescriptionSummary: participantId, active (int, at least 0), countedAt; nothing else. */
        public static Integer resourceSummary(String body, UUID participantId) {
            try {
                JsonNode n = Json.read(body);
                if (!n.isObject() || n.size() != 3 || !validCount(n.get("active"))
                        || !validDateTime(n.get("countedAt")) || !n.path("participantId").isString()
                        || !participantId.equals(UUID.fromString(n.get("participantId").asString()))) {
                    return null;
                }
                return n.get("active").asInt();
            } catch (RuntimeException e) {
                return null;
            }
        }

        /** activeContractSummary: agreements and negotiations (int, at least 0), countedAt; nothing else. */
        public static Integer contractSummary(String body) {
            try {
                JsonNode n = Json.read(body);
                if (!n.isObject() || n.size() != 3 || !validCount(n.get("agreements"))
                        || !validCount(n.get("negotiations")) || !validDateTime(n.get("countedAt"))) {
                    return null;
                }
                return n.get("agreements").asInt() + n.get("negotiations").asInt();
            } catch (RuntimeException e) {
                return null;
            }
        }

        /** tier1Users: participantId, userIds (strings), recordedBy ONBOARDING or BACKFILL. */
        public static List<String> tier1Users(String body) {
            try {
                JsonNode n = Json.read(body);
                JsonNode ids = n.get("userIds");
                if (!n.isObject() || ids == null || !ids.isArray()) {
                    return null;
                }
                List<String> out = new ArrayList<>();
                for (JsonNode id : ids) {
                    if (!id.isString()) {
                        return null;
                    }
                    out.add(id.asString());
                }
                return out;
            } catch (RuntimeException e) {
                return null;
            }
        }

        static boolean validCount(JsonNode n) {
            return n != null && n.isIntegralNumber() && n.canConvertToInt() && n.asInt() >= 0;
        }

        static boolean validDateTime(JsonNode n) {
            if (n == null || !n.isString()) {
                return false;
            }
            try {
                OffsetDateTime.parse(n.asString());
                return true;
            } catch (RuntimeException e) {
                return false;
            }
        }
    }
}
