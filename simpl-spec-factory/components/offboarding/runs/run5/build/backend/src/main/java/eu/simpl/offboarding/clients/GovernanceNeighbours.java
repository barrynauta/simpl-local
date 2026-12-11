package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.clients.NeighbourHttp.Resp;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

/** Catalogue (I8), Onboarding (I14) and Users and Roles (I13) on the governance authority agent. */
@Component
public class GovernanceNeighbours {
  /** Outcome of disabling one Tier 1 account. */
  public enum AccountOutcome { DISABLED, ALREADY_DONE, FAILED }

  private final NeighbourHttp http;
  private final ServiceTokens tokens;
  private final Settings settings;

  public GovernanceNeighbours(NeighbourHttp http, ServiceTokens tokens, Settings settings) {
    this.http = http;
    this.tokens = tokens;
    this.settings = settings;
  }

  /** getActiveResourceDescriptionSummary; the active count, or null when the check is not possible (C5). */
  public Integer activeResourceDescriptions(String participantId, Ctx ctx, Instant deadline) {
    try {
      Resp r = http.send("GET", settings.catalogueBaseUrl + "/participants/" + participantId
          + "/activeResourceDescriptionSummary", tokens.service(ServiceTokens.RESOURCE_DESCRIPTION_READ), null, null,
          ctx, deadline, NeighbourHttp.CHECK_RETRY);
      if (r.status() != 200) {
        return null;
      }
      JsonNode n = Json.tryParse(r.body());
      if (!validSummary(n, participantId)) {
        return null;
      }
      return n.get("active").asInt();
    } catch (Unavailable e) {
      return null;
    }
  }

  static boolean validSummary(JsonNode n, String participantId) {
    if (n == null || !n.isObject() || n.size() != 3) {
      return false;
    }
    JsonNode active = n.get("active");
    return active != null && active.isIntegralNumber() && active.canConvertToInt() && active.asInt() >= 0
        && participantId.equalsIgnoreCase(Json.text(n, "participantId")) && dateTime(Json.text(n, "countedAt"));
  }

  public static boolean dateTime(String s) {
    if (s == null) {
      return false;
    }
    try {
      OffsetDateTime.parse(s);
      return true;
    } catch (RuntimeException e) {
      return false;
    }
  }

  /** getParticipantTier1Users (D105); Unavailable on any answer but a valid 200. */
  public List<String> tier1Users(String participantId, Ctx ctx, Instant deadline) {
    Resp r = http.send("GET", settings.onboardingBaseUrl + "/participants/" + participantId + "/tier1Users",
        tokens.service(ServiceTokens.TIER1_USERS_READ), null, null, ctx, deadline, NeighbourHttp.NEIGHBOUR_RETRY);
    JsonNode n = r.status() == 200 ? Json.tryParse(r.body()) : null;
    if (n == null || !n.path("userIds").isArray()) {
      throw new Unavailable("tier1Users answered " + r.status());
    }
    List<String> ids = new ArrayList<>();
    for (JsonNode id : n.get("userIds")) {
      if (!id.isString()) {
        throw new Unavailable("tier1Users answered a malformed body");
      }
      if (!ids.contains(id.asString())) {
        ids.add(id.asString());
      }
    }
    return ids;
  }

  /** Reads the user and writes it back whole with enabled false (M1, A27). */
  public AccountOutcome disable(String userId, String operatorId, Ctx ctx, Instant deadline) {
    String url = settings.usersRolesBaseUrl + "/users/" + URLEncoder.encode(userId, StandardCharsets.UTF_8);
    Map<String, String> headers = Map.of("X-Simpl-Operator-Id", operatorId);
    try {
      String token = tokens.service(ServiceTokens.USER_DISABLE);
      Resp read = http.send("GET", url, token, null, headers, ctx, deadline, NeighbourHttp.NEIGHBOUR_RETRY);
      if (read.status() == 404) {
        return AccountOutcome.ALREADY_DONE;
      }
      JsonNode user = read.status() == 200 ? Json.tryParse(read.body()) : null;
      if (user == null || !user.isObject()) {
        return AccountOutcome.FAILED;
      }
      if (user.has("enabled") && !user.get("enabled").asBoolean(true)) {
        return AccountOutcome.ALREADY_DONE;
      }
      ObjectNode update = ((ObjectNode) user).deepCopy();
      update.remove("password");
      update.put("enabled", false);
      Resp put = http.send("PUT", url, token, Json.write(update), headers, ctx, deadline,
          NeighbourHttp.NEIGHBOUR_RETRY);
      return put.ok() ? AccountOutcome.DISABLED : AccountOutcome.FAILED;
    } catch (DeadlineExceeded e) {
      throw e;
    } catch (Unavailable e) {
      return AccountOutcome.FAILED;
    }
  }
}
