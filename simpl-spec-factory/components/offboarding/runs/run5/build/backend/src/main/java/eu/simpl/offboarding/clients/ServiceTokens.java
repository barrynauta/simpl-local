package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * Tokens from Keycloak (E101): service tokens per scope (client credentials) and the exchange of the
 * operator's token for one with the Identity Provider's audience (RFC 8693, O6).
 */
@Component
public class ServiceTokens {
  public static final String PARTICIPANT_READ = "participant:read";
  public static final String PARTICIPANT_OFFBOARD = "participant:offboard";
  public static final String RESOURCE_DESCRIPTION_READ = "resourceDescription:read";
  public static final String USER_DISABLE = "user:disable";
  public static final String TIER1_USERS_READ = "tier1Users:read";

  private record Cached(String token, Instant expires) {}

  private final Map<String, Cached> cache = new ConcurrentHashMap<>();
  private final HttpClient client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
      .connectTimeout(Duration.ofSeconds(5)).build();
  private final Settings settings;

  public ServiceTokens(Settings settings) {
    this.settings = settings;
  }

  public String service(String scope) {
    Cached c = cache.get(scope);
    if (c != null && Instant.now().isBefore(c.expires)) {
      return c.token;
    }
    Map<String, String> form = new LinkedHashMap<>();
    form.put("grant_type", "client_credentials");
    form.put("scope", scope);
    Cached fresh = request(form);
    cache.put(scope, fresh);
    return fresh.token;
  }

  public String exchange(String subjectToken) {
    Map<String, String> form = new LinkedHashMap<>();
    form.put("grant_type", "urn:ietf:params:oauth:grant-type:token-exchange");
    form.put("subject_token", subjectToken);
    form.put("subject_token_type", "urn:ietf:params:oauth:token-type:access_token");
    form.put("requested_token_type", "urn:ietf:params:oauth:token-type:access_token");
    form.put("audience", settings.exchangeAudience);
    return request(form).token;
  }

  private Cached request(Map<String, String> form) {
    form.put("client_id", settings.clientId);
    form.put("client_secret", settings.clientSecret);
    String body = form.entrySet().stream()
        .map(e -> enc(e.getKey()) + "=" + enc(e.getValue())).collect(Collectors.joining("&"));
    HttpRequest req = HttpRequest.newBuilder(URI.create(settings.tokenUrl)).timeout(Duration.ofSeconds(10))
        .header("Content-Type", "application/x-www-form-urlencoded")
        .POST(HttpRequest.BodyPublishers.ofString(body)).build();
    for (int attempt = 0; attempt < 2; attempt++) {
      try {
        HttpResponse<String> r = client.send(req, HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() == 200) {
          JsonNode n = Json.parse(r.body());
          String token = Json.text(n, "access_token");
          int expiresIn = n.path("expires_in").asInt(60);
          return new Cached(token, Instant.now().plusSeconds(Math.max(1, expiresIn - 15)));
        }
        throw new Unavailable("token endpoint answered " + r.statusCode());
      } catch (IOException e) {
        if (attempt == 1) {
          throw new Unavailable("token endpoint unreachable");
        }
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new Unavailable("interrupted");
      }
    }
    throw new Unavailable("token endpoint unreachable");
  }

  private static String enc(String s) {
    return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
  }
}
