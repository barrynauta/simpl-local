package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.clients.NeighbourHttp.Resp;
import eu.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/** Calls to the Identity Provider Tier 1 (I3 to I6). */
@Component
public class IdentityProviderClient {
  public static final int PAGE_SIZE = 100;
  private static final int MAX_PAGES = 100;

  /** One credential of a list read. */
  public record Credential(String credentialId, CredentialStatus status) {}

  private final NeighbourHttp http;
  private final ServiceTokens tokens;
  private final String base;

  public IdentityProviderClient(NeighbourHttp http, ServiceTokens tokens, Settings settings) {
    this.http = http;
    this.tokens = tokens;
    this.base = settings.idpBaseUrl;
  }

  /** getParticipant with a service token participant:read; null for 404; Unavailable otherwise. */
  public Participant getParticipant(String participantId, Ctx ctx, Instant deadline) {
    Resp r = http.send("GET", base + "/participants/" + participantId, tokens.service(ServiceTokens.PARTICIPANT_READ),
        null, null, ctx, deadline, NeighbourHttp.NEIGHBOUR_RETRY);
    if (r.status() == 404) {
      return null;
    }
    Participant p = r.status() == 200 ? Participant.parse(Json.tryParse(r.body())) : null;
    if (p == null) {
      throw new Unavailable("participant read answered " + r.status());
    }
    return p;
  }

  /** The status read back (M5, D134); Unavailable when it cannot be read. */
  public ParticipantStatus readStatus(String participantId, Ctx ctx, Instant deadline) {
    Resp r = http.send("GET", base + "/participants/" + participantId + "/status",
        tokens.service(ServiceTokens.PARTICIPANT_READ), null, null, ctx, deadline, NeighbourHttp.NEIGHBOUR_RETRY);
    if (r.status() == 200) {
      String s = Json.text(Json.tryParse(r.body()), "status");
      try {
        if (s != null) {
          return ParticipantStatus.valueOf(s);
        }
      } catch (IllegalArgumentException e) {
        // fall through
      }
    }
    throw new Unavailable("status read answered " + r.status());
  }

  /** updateParticipantStatus with a service token participant:offboard; true when it answered 2xx. */
  public boolean setStatus(String participantId, ParticipantStatus status, Ctx ctx, Instant deadline) {
    try {
      Resp r = http.send("PUT", base + "/participants/" + participantId + "/status",
          tokens.service(ServiceTokens.PARTICIPANT_OFFBOARD), "{\"status\":\"" + status.name() + "\"}", null, ctx,
          deadline, NeighbourHttp.NEIGHBOUR_RETRY);
      return r.ok();
    } catch (DeadlineExceeded e) {
      throw e;
    } catch (Unavailable e) {
      return false;
    }
  }

  /** Reads every page of the credential list with one status (M3, D149), with the exchanged token. */
  public List<Credential> listCredentials(String participantId, CredentialStatus status, String token, Ctx ctx,
      Instant deadline) {
    List<Credential> all = new ArrayList<>();
    for (int page = 0; page < MAX_PAGES; page++) {
      String url = base + "/participants/" + participantId + "/credentials?status=" + status.name() + "&page=" + page
          + "&pageSize=" + PAGE_SIZE;
      Resp r = http.send("GET", url, token, null, null, ctx, deadline, NeighbourHttp.NEIGHBOUR_RETRY);
      JsonNode n = r.status() == 200 ? Json.tryParse(r.body()) : null;
      if (n == null || !n.path("items").isArray()) {
        throw new Unavailable("credential list answered " + r.status());
      }
      JsonNode items = n.get("items");
      for (JsonNode item : items) {
        String id = Json.text(item, "credentialId");
        if (id != null) {
          CredentialStatus cs = Participant.credentialStatus(Json.text(item, "status"));
          all.add(new Credential(id, cs == null ? status : cs));
        }
      }
      if (items.size() < PAGE_SIZE) {
        return all;
      }
    }
    return all;
  }

  /** Reads one credential's status just before its revocation (A25); Unavailable when it cannot be read. */
  public CredentialStatus credentialStatus(String credentialId, String token, Ctx ctx, Instant deadline) {
    Resp r = http.send("GET", base + "/credentials/" + enc(credentialId), token, null, null, ctx, deadline,
        NeighbourHttp.NEIGHBOUR_RETRY);
    CredentialStatus s = r.status() == 200
        ? Participant.credentialStatus(Json.text(Json.tryParse(r.body()), "status")) : null;
    if (s == null) {
      throw new Unavailable("credential read answered " + r.status());
    }
    return s;
  }

  /** updateCredential with the reason the published body requires (M3); true on 2xx. */
  public boolean changeCredential(String credentialId, CredentialStatus status, String reason, String token, Ctx ctx,
      Instant deadline) {
    String body = Json.write(Json.object().put("status", status.name()).put("reason", reason));
    try {
      return http.send("PATCH", base + "/credentials/" + enc(credentialId), token, body, null, ctx, deadline,
          NeighbourHttp.NEIGHBOUR_RETRY).ok();
    } catch (DeadlineExceeded e) {
      throw e;
    } catch (Unavailable e) {
      return false;
    }
  }

  private static String enc(String s) {
    return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
  }
}
