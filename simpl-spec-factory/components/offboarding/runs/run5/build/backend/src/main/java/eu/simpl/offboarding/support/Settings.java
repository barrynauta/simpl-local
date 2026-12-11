package eu.simpl.offboarding.support;

import java.time.Duration;
import java.time.Period;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Every duration and limit as configuration by environment variable, with the specs' defaults (E107). */
@Component
public class Settings {
  public final Duration callTimeout;
  public final List<Duration> retryWaits;
  public final Duration checksDeadline;
  public final Duration callDeadline;
  public final Duration lockTtl;
  public final int breakerFailures;
  public final Duration breakerOpen;
  public final int expiryWorkingDays;
  public final Duration fixedExpiry;
  public final ZoneId timeZone;
  public final Period auditRetention;
  public final String dataSpaceName;
  public final String authorityName;
  public final String authorityContact;
  public final int maxAgents;
  public final int bodyLimit;
  public final String idpBaseUrl;
  public final String catalogueBaseUrl;
  public final String onboardingBaseUrl;
  public final String usersRolesBaseUrl;
  public final String tokenUrl;
  public final String clientId;
  public final String clientSecret;
  public final String exchangeAudience;
  public final String jwtIssuer;
  public final String jwkSetUri;
  public final String audience;
  public final String agentCaFile;
  public final String clientCertFile;
  public final String clientKeyFile;
  public final List<String> allowedAgentSuffixes;
  public final List<String> blockedRanges;
  public final List<String> ownRanges;
  public final int agentPort;
  public final String kafkaBootstrap;
  public final String kafkaTopic;
  public final boolean testClock;
  public final int managementPort;
  public final String ownerUser;
  public final String ownerPassword;
  public final String retentionUser;
  public final String retentionPassword;
  public final String jdbcUrl;
  public final boolean migrationRequired;

  public Settings(Environment env) {
    callTimeout = dur(env, "OFFBOARDING_CALL_TIMEOUT", "PT10S");
    retryWaits = Arrays.stream(env.getProperty("OFFBOARDING_RETRY_WAITS", "PT1S,PT2S").split(","))
        .map(String::trim).filter(s -> !s.isEmpty()).map(Duration::parse).toList();
    checksDeadline = dur(env, "OFFBOARDING_CHECKS_DEADLINE", "PT30S");
    callDeadline = dur(env, "OFFBOARDING_CALL_DEADLINE", "PT60S");
    lockTtl = dur(env, "OFFBOARDING_LOCK_TTL", "PT120S");
    breakerFailures = Integer.parseInt(env.getProperty("OFFBOARDING_BREAKER_FAILURES", "5"));
    breakerOpen = dur(env, "OFFBOARDING_BREAKER_OPEN", "PT60S");
    expiryWorkingDays = Integer.parseInt(env.getProperty("OFFBOARDING_FORCED_REQUEST_EXPIRY_WORKING_DAYS", "3"));
    String fixed = env.getProperty("OFFBOARDING_FORCED_REQUEST_EXPIRY", "");
    fixedExpiry = fixed.isBlank() ? null : Duration.parse(fixed.trim());
    timeZone = ZoneId.of(env.getProperty("OFFBOARDING_TIME_ZONE", "Europe/Brussels"));
    auditRetention = Period.parse(env.getProperty("OFFBOARDING_AUDIT_RETENTION", "P10Y"));
    dataSpaceName = required(env, "OFFBOARDING_DATA_SPACE_NAME");
    authorityName = required(env, "OFFBOARDING_AUTHORITY_NAME");
    authorityContact = required(env, "OFFBOARDING_AUTHORITY_CONTACT");
    maxAgents = Integer.parseInt(env.getProperty("OFFBOARDING_MAX_AGENTS", "20"));
    bodyLimit = Integer.parseInt(env.getProperty("OFFBOARDING_BODY_LIMIT", "16384"));
    idpBaseUrl = env.getProperty("OFFBOARDING_IDP_BASE_URL", "http://stubs:8080/idp/tier1/v2");
    catalogueBaseUrl = env.getProperty("OFFBOARDING_CATALOGUE_BASE_URL", "http://stubs:8080/catalogue/v1");
    onboardingBaseUrl = env.getProperty("OFFBOARDING_ONBOARDING_BASE_URL", "http://stubs:8080/onboarding/v1");
    usersRolesBaseUrl = env.getProperty("OFFBOARDING_USERSROLES_BASE_URL", "http://stubs:8080/usersroles");
    tokenUrl = env.getProperty("OFFBOARDING_TOKEN_URL",
        "http://keycloak:8180/realms/simpl/protocol/openid-connect/token");
    clientId = env.getProperty("OFFBOARDING_CLIENT_ID", "offboarding-be");
    clientSecret = env.getProperty("OFFBOARDING_CLIENT_SECRET", "");
    exchangeAudience = env.getProperty("OFFBOARDING_EXCHANGE_AUDIENCE", "identity-provider");
    jwtIssuer = env.getProperty("OFFBOARDING_JWT_ISSUER", "http://localhost:8483/realms/simpl");
    jwkSetUri = env.getProperty("OFFBOARDING_JWK_SET_URI",
        "http://keycloak:8180/realms/simpl/protocol/openid-connect/certs");
    audience = env.getProperty("OFFBOARDING_JWT_AUDIENCE", "offboarding-be");
    agentCaFile = env.getProperty("OFFBOARDING_AGENT_CA_FILE", "/certs/ca.pem");
    clientCertFile = env.getProperty("OFFBOARDING_CLIENT_CERT_FILE", "/certs/ga-client.pem");
    clientKeyFile = env.getProperty("OFFBOARDING_CLIENT_KEY_FILE", "/certs/ga-client.key");
    allowedAgentSuffixes = list(env, "OFFBOARDING_ALLOWED_AGENT_SUFFIXES", ".example");
    blockedRanges = list(env, "OFFBOARDING_BLOCKED_ADDRESS_RANGES",
        "127.0.0.0/8,::1/128,169.254.0.0/16,fe80::/10,10.0.0.0/8,172.16.0.0/12,192.168.0.0/16,fc00::/7");
    ownRanges = list(env, "OFFBOARDING_OWN_ADDRESS_RANGES", "");
    agentPort = Integer.parseInt(env.getProperty("OFFBOARDING_AGENT_PORT", "443"));
    kafkaBootstrap = env.getProperty("OFFBOARDING_KAFKA_BOOTSTRAP", "kafka:9092");
    kafkaTopic = env.getProperty("OFFBOARDING_KAFKA_TOPIC", "notifications");
    testClock = Boolean.parseBoolean(env.getProperty("OFFBOARDING_TEST_CLOCK", "false"));
    managementPort = Integer.parseInt(env.getProperty("OFFBOARDING_MANAGEMENT_PORT", "8081"));
    ownerUser = env.getProperty("OFFBOARDING_DB_OWNER_USER", "offboarding_owner");
    ownerPassword = env.getProperty("OFFBOARDING_DB_OWNER_PASSWORD", "");
    retentionUser = env.getProperty("OFFBOARDING_DB_RETENTION_USER", "offboarding_retention");
    retentionPassword = env.getProperty("OFFBOARDING_DB_RETENTION_PASSWORD", "");
    jdbcUrl = env.getProperty("spring.datasource.url", "jdbc:postgresql://postgres:5432/offboarding");
    migrationRequired = Boolean.parseBoolean(env.getProperty("OFFBOARDING_MIGRATION_REQUIRED", "true"));
  }

  private static Duration dur(Environment env, String key, String def) {
    return Duration.parse(env.getProperty(key, def).trim());
  }

  private static List<String> list(Environment env, String key, String def) {
    return Arrays.stream(env.getProperty(key, def).split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
  }

  /** OFFB-12/AC11: refuse to start and name the missing value. */
  static String required(Environment env, String key) {
    String v = env.getProperty(key);
    if (v == null || v.isBlank()) {
      throw new IllegalStateException("Missing configuration value " + key);
    }
    return v.trim();
  }
}
