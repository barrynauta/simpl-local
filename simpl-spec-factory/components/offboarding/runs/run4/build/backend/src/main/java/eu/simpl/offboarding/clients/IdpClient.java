package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.Participant;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.observability.Json;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** The Identity Provider Tier 1 operations the service uses (I3 to I6). */
@Component
public class IdpClient {

    public static final int PAGE_SIZE = 100;

    private final NeighbourHttp http;
    private final TokenService tokens;
    private final String base;

    public IdpClient(NeighbourHttp http, TokenService tokens, OffboardingProperties props) {
        this.http = http;
        this.tokens = tokens;
        this.base = props.idpBaseUrl();
    }

    /** Answer of a participant read. */
    public sealed interface ParticipantRead permits Found, NotFound, Unavailable {
    }

    public record Found(Participant participant) implements ParticipantRead {
    }

    public record NotFound() implements ParticipantRead {
    }

    public record Unavailable(String cause) implements ParticipantRead {
    }

    /** getParticipant with a service token of scope participant:read (I3). */
    public ParticipantRead getParticipant(UUID id, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("participant:read", deadline);
        if (token.isEmpty()) {
            return new Unavailable("no service token");
        }
        NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri("/participants/" + id), token.get()), deadline, NeighbourHttp.WRITE_RETRY);
        if (reply.status() == 404) {
            return new NotFound();
        }
        if (reply.status() != 200) {
            return new Unavailable("status " + reply.status());
        }
        Participant participant = parseParticipant(id, Json.parse(reply.body()));
        return participant == null ? new Unavailable("invalid body") : new Found(participant);
    }

    /** getParticipantStatus, the read-back after a status change; empty when it cannot be read. */
    public Optional<ParticipantStatus> getStatus(UUID id, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("participant:read", deadline);
        if (token.isEmpty()) {
            return Optional.empty();
        }
        NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri("/participants/" + id + "/status"), token.get()), deadline, NeighbourHttp.WRITE_RETRY);
        if (reply.status() != 200) {
            return Optional.empty();
        }
        JsonNode node = Json.parse(reply.body());
        return node == null ? Optional.empty() : enumValue(ParticipantStatus.class, node.path("status"));
    }

    /** updateParticipantStatus with a service token of scope participant:offboard (I4); true on 200. */
    public boolean setStatus(UUID id, ParticipantStatus status, Deadline deadline) {
        Optional<String> token = tokens.serviceToken("participant:offboard", deadline);
        if (token.isEmpty()) {
            return false;
        }
        String body = Json.write(Map.of("status", status.name()));
        NeighbourHttp.Call call = new NeighbourHttp.Call("PUT", uri("/participants/" + id + "/status"), token.get(), body, Map.of(), null);
        return http.send(call, deadline, NeighbourHttp.WRITE_RETRY).status() == 200;
    }

    /** A credential as listed. */
    public record CredentialRef(String credentialId, CredentialStatus status) {
    }

    /** Every credential of the participant with this status, read in pages of 100 until a page is short (M3); empty on failure. */
    public Optional<List<CredentialRef>> listCredentials(UUID id, CredentialStatus status, String token, Deadline deadline) {
        List<CredentialRef> all = new ArrayList<>();
        for (int page = 0; page < 1000; page++) {
            URI uri = uri("/participants/" + id + "/credentials?status=" + status.name() + "&page=" + page + "&pageSize=" + PAGE_SIZE);
            NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri, token), deadline, NeighbourHttp.WRITE_RETRY);
            JsonNode items = reply.status() == 200 ? itemsOf(Json.parse(reply.body())) : null;
            if (items == null) {
                return Optional.empty();
            }
            for (JsonNode item : items) {
                Optional<CredentialStatus> itemStatus = enumValue(CredentialStatus.class, item.path("status"));
                String credentialId = item.path("credentialId").isString() ? item.path("credentialId").asString() : null;
                if (credentialId != null && itemStatus.orElse(status) == status) {
                    all.add(new CredentialRef(credentialId, status));
                }
            }
            if (items.size() < PAGE_SIZE) {
                return Optional.of(all);
            }
        }
        return Optional.of(all);
    }

    /** getCredential just before a revocation (A25); empty when it cannot be read. */
    public Optional<CredentialStatus> getCredentialStatus(String credentialId, String token, Deadline deadline) {
        NeighbourHttp.Reply reply = http.send(NeighbourHttp.Call.get(uri("/credentials/" + encode(credentialId)), token), deadline, NeighbourHttp.WRITE_RETRY);
        if (reply.status() != 200) {
            return Optional.empty();
        }
        JsonNode node = Json.parse(reply.body());
        return node == null ? Optional.empty() : enumValue(CredentialStatus.class, node.path("status"));
    }

    /** updateCredential with the reason the published body requires (I6, M3); true on 200. */
    public boolean patchCredential(String credentialId, CredentialStatus status, String reason, String token, Deadline deadline) {
        String body = Json.write(Map.of("status", status.name(), "reason", reason));
        NeighbourHttp.Call call = new NeighbourHttp.Call("PATCH", uri("/credentials/" + encode(credentialId)), token, body, Map.of(), null);
        return http.send(call, deadline, NeighbourHttp.WRITE_RETRY).status() == 200;
    }

    private URI uri(String path) {
        return URI.create(base + path);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static JsonNode itemsOf(JsonNode page) {
        if (page == null || !page.isObject()) {
            return null;
        }
        JsonNode items = page.get("items");
        if (items == null || items.isNull()) {
            return Json.MAPPER.createArrayNode();
        }
        return items.isArray() ? items : null;
    }

    static Participant parseParticipant(UUID id, JsonNode node) {
        if (node == null || !node.isObject()) {
            return null;
        }
        Optional<ParticipantStatus> status = enumValue(ParticipantStatus.class, node.path("status"));
        if (status.isEmpty()) {
            return null;
        }
        Set<ParticipantRole> roles = EnumSet.noneOf(ParticipantRole.class);
        for (JsonNode role : node.path("participantRoles")) {
            enumValue(ParticipantRole.class, role).ifPresent(roles::add);
        }
        List<Participant.Agent> agents = new ArrayList<>();
        for (JsonNode agent : node.path("agents")) {
            agents.add(new Participant.Agent(text(agent.path("tier2Fqdn")), text(agent.path("credentialId")),
                    enumValue(CredentialStatus.class, agent.path("credentialStatus")).orElse(null)));
        }
        return new Participant(id, text(node.path("organization")), text(node.path("applicantEmail")),
                node.path("isAuthority").asBoolean(false), status.get(), roles, agents);
    }

    private static String text(JsonNode node) {
        return node != null && node.isString() ? node.asString() : null;
    }

    static <E extends Enum<E>> Optional<E> enumValue(Class<E> type, JsonNode node) {
        if (node == null || !node.isString()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Enum.valueOf(type, node.asString()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
