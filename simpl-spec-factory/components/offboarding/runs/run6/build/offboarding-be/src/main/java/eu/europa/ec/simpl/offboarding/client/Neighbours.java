package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.Model.Agent;
import eu.europa.ec.simpl.offboarding.domain.Model.Participant;
import eu.europa.ec.simpl.offboarding.domain.Model.ParticipantStatus;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

/** Calls to the governance authority side neighbours (I3 to I8, I13, I14), with the tokens of E101, D150. */
public class Neighbours {
    public static final JsonMapper JSON = JsonMapper.builder().build();

    /** Answer of a read: found, not found, or failed. */
    public record Read<T>(T value, boolean notFound) {}

    public record Credential(String credentialId, String status) {}

    public record User(String id, boolean enabled, ObjectNode raw) {}

    private final HttpCaller http;
    private final TokenProvider tokens;
    private final String idp;
    private final String catalogue;
    private final String onboarding;
    private final String usersroles;

    public Neighbours(
            HttpCaller http, TokenProvider tokens, String idp, String catalogue, String onboarding, String usersroles) {
        this.http = http;
        this.tokens = tokens;
        this.idp = strip(idp);
        this.catalogue = strip(catalogue);
        this.onboarding = strip(onboarding);
        this.usersroles = strip(usersroles);
    }

    private static String strip(String s) {
        return s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }

    private Map<String, String> bearer(String token) {
        return Map.of("Authorization", "Bearer " + token, "Accept", "application/json");
    }

    /** getParticipant with the service token (scope participant:read). */
    public Read<Participant> participant(String id, CallContext ctx) throws CallFailure, BadAnswer {
        HttpCaller.Response r =
                http.call("GET", URI.create(idp + "/participants/" + id), bearer(tokens.service()), null, ctx, true);
        if (r.status() == 404) {
            return new Read<>(null, true);
        }
        expect(r, 200);
        return new Read<>(parseParticipant(r.body()), false);
    }

    static Participant parseParticipant(String body) throws BadAnswer {
        try {
            JsonNode n = JSON.readTree(body);
            String id = text(n, "id");
            ParticipantStatus status = ParticipantStatus.valueOf(text(n, "status"));
            Set<String> roles = new LinkedHashSet<>();
            JsonNode pr = n.get("participantRoles");
            if (pr != null && pr.isArray()) {
                pr.forEach(x -> roles.add(x.asString()));
            }
            if (roles.isEmpty()) {
                roles.add("PROVIDER");
                roles.add("CONSUMER");
            }
            List<Agent> agents = new ArrayList<>();
            JsonNode ag = n.get("agents");
            if (ag != null && ag.isArray()) {
                for (JsonNode a : ag) {
                    agents.add(new Agent(
                            a.path("tier2Fqdn").asString(""),
                            a.path("credentialId").asString(""),
                            a.path("credentialStatus").asString("")));
                }
            }
            JsonNode email = n.get("applicantEmail");
            return new Participant(
                    id,
                    n.path("organization").asString(""),
                    email == null || email.isNull() || email.asString("").isBlank() ? null : email.asString(),
                    n.path("isAuthority").asBoolean(false),
                    status,
                    roles,
                    agents);
        } catch (RuntimeException e) {
            throw new BadAnswer("participant answer does not match the contract");
        }
    }

    /** getParticipantStatus (read-back after a status change, M5) with the service token. */
    public ParticipantStatus status(String id, CallContext ctx) throws CallFailure, BadAnswer {
        HttpCaller.Response r = http.call(
                "GET", URI.create(idp + "/participants/" + id + "/status"), bearer(tokens.service()), null, ctx, true);
        expect(r, 200);
        try {
            return ParticipantStatus.valueOf(text(JSON.readTree(r.body()), "status"));
        } catch (RuntimeException e) {
            throw new BadAnswer("status answer does not match the contract");
        }
    }

    /** updateParticipantStatus with the service token (scope participant:offboard); returns the HTTP status. */
    public int setStatus(String id, ParticipantStatus status, CallContext ctx) throws CallFailure {
        String body = "{\"status\":\"" + status.name() + "\"}";
        return http.call(
                        "PUT",
                        URI.create(idp + "/participants/" + id + "/status"),
                        bearer(tokens.service()),
                        body,
                        ctx,
                        true)
                .status();
    }

    /** The credential list of one status, all pages of 100 until a page comes back short (M3, D149). */
    public List<Credential> credentials(String participantId, String status, String exchanged, CallContext ctx)
            throws CallFailure, BadAnswer {
        List<Credential> out = new ArrayList<>();
        for (int page = 0; page < 10_000; page++) {
            URI uri = URI.create(idp + "/participants/" + participantId + "/credentials?status=" + status + "&page="
                    + page + "&pageSize=100");
            HttpCaller.Response r = http.call("GET", uri, bearer(exchanged), null, ctx, true);
            expect(r, 200);
            int count;
            try {
                JsonNode items = JSON.readTree(r.body()).get("items");
                count = 0;
                if (items != null && items.isArray()) {
                    for (JsonNode c : items) {
                        out.add(new Credential(
                                c.path("credentialId").asString(),
                                c.path("status").asString(status)));
                        count++;
                    }
                } else if (items != null && !items.isNull()) {
                    throw new BadAnswer("credential list does not match the contract");
                }
            } catch (RuntimeException e) {
                throw new BadAnswer("credential list does not match the contract");
            }
            if (count < 100) {
                return out;
            }
        }
        return out;
    }

    /** GET /credentials/{id}: the status just before a revocation (A25). */
    public String credentialStatus(String credentialId, String exchanged, CallContext ctx)
            throws CallFailure, BadAnswer {
        HttpCaller.Response r =
                http.call("GET", URI.create(idp + "/credentials/" + credentialId), bearer(exchanged), null, ctx, true);
        expect(r, 200);
        try {
            return text(JSON.readTree(r.body()), "status");
        } catch (RuntimeException e) {
            throw new BadAnswer("credential answer does not match the contract");
        }
    }

    /** updateCredential with the exchanged operator token; the published body requires a reason (M3). */
    public int updateCredential(String credentialId, String status, String reason, String exchanged, CallContext ctx)
            throws CallFailure {
        ObjectNode body = JSON.createObjectNode();
        body.put("status", status);
        body.put("reason", reason);
        return http.call(
                        "PATCH",
                        URI.create(idp + "/credentials/" + credentialId),
                        bearer(exchanged),
                        JSON.writeValueAsString(body),
                        ctx,
                        true)
                .status();
    }

    /** getActiveResourceDescriptionSummary with the service token (scope resourceDescription:read). */
    public Integer activeResourceDescriptions(String participantId, CallContext ctx) {
        try {
            HttpCaller.Response r = http.call(
                    "GET",
                    URI.create(catalogue + "/participants/" + participantId + "/activeResourceDescriptionSummary"),
                    bearer(tokens.service()),
                    null,
                    ctx,
                    true);
            if (r.status() != 200) {
                return null;
            }
            JsonNode n = JSON.readTree(r.body());
            if (!n.isObject()
                    || n.size() != 3
                    || !n.path("participantId").isString()
                    || !n.path("active").isIntegralNumber()
                    || n.path("active").asLong() < 0
                    || n.path("active").asLong() > Integer.MAX_VALUE
                    || !n.path("countedAt").isString()) {
                return null;
            }
            java.util.UUID.fromString(n.path("participantId").asString());
            OffsetDateTime.parse(n.path("countedAt").asString());
            return n.path("active").asInt();
        } catch (CallFailure | RuntimeException e) {
            return null;
        }
    }

    /** getParticipantTier1Users of Onboarding (D105) with the service token (scope tier1Users:read). */
    public List<String> tier1Users(String participantId, CallContext ctx) throws CallFailure, BadAnswer {
        HttpCaller.Response r = http.call(
                "GET",
                URI.create(onboarding + "/participants/" + participantId + "/tier1Users"),
                bearer(tokens.service()),
                null,
                ctx,
                true);
        expect(r, 200);
        try {
            JsonNode ids = JSON.readTree(r.body()).get("userIds");
            if (ids == null || !ids.isArray()) {
                throw new BadAnswer("tier1Users answer does not match the contract");
            }
            List<String> out = new ArrayList<>();
            for (JsonNode x : ids) {
                if (!x.isString()) {
                    throw new BadAnswer("tier1Users answer does not match the contract");
                }
                out.add(x.asString());
            }
            return out;
        } catch (RuntimeException e) {
            throw new BadAnswer("tier1Users answer does not match the contract");
        }
    }

    /** getUserById of Users and Roles with the service token and X-Simpl-Operator-Id (A27). */
    public Read<User> user(String userId, String operatorId, CallContext ctx) throws CallFailure, BadAnswer {
        HttpCaller.Response r =
                http.call("GET", URI.create(usersroles + "/users/" + userId), userHeaders(operatorId), null, ctx, true);
        if (r.status() == 404) {
            return new Read<>(null, true);
        }
        expect(r, 200);
        try {
            JsonNode n = JSON.readTree(r.body());
            if (!n.isObject()) {
                throw new BadAnswer("user answer does not match the contract");
            }
            return new Read<>(new User(userId, n.path("enabled").asBoolean(true), (ObjectNode) n), false);
        } catch (RuntimeException e) {
            throw new BadAnswer("user answer does not match the contract");
        }
    }

    /** updateUserById: the user written back whole with enabled false (M1). */
    public int disableUser(User user, String operatorId, CallContext ctx) throws CallFailure {
        ObjectNode body = user.raw().deepCopy();
        body.put("enabled", false);
        return http.call(
                        "PUT",
                        URI.create(usersroles + "/users/" + user.id()),
                        userHeaders(operatorId),
                        JSON.writeValueAsString(body),
                        ctx,
                        true)
                .status();
    }

    private Map<String, String> userHeaders(String operatorId) throws CallFailure {
        String clean = operatorId == null ? "" : operatorId.replaceAll("[\\r\\n\\p{Cntrl}]", "");
        return Map.of(
                "Authorization",
                "Bearer " + tokens.service(),
                "Accept",
                "application/json",
                "X-Simpl-Operator-Id",
                clean);
    }

    private static void expect(HttpCaller.Response r, int status) throws BadAnswer {
        if (r.status() != status) {
            throw new BadAnswer("unexpected status " + r.status());
        }
    }

    private static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        if (v == null || !v.isString()) {
            throw new IllegalArgumentException("missing " + field);
        }
        return v.asString();
    }

    /** An HTTP answer other than the expected one, or a body that does not match the contract. */
    public static class BadAnswer extends Exception {
        public BadAnswer(String message) {
            super(message);
        }
    }
}
