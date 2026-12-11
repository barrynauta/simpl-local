package eu.simpl.offboarding.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import tools.jackson.databind.JsonNode;

class SupportUnitTest {
  private static MockEnvironment env() {
    return new MockEnvironment().withProperty("OFFBOARDING_DATA_SPACE_NAME", " Space ")
        .withProperty("OFFBOARDING_AUTHORITY_NAME", "Authority").withProperty("OFFBOARDING_AUTHORITY_CONTACT", "a@b.eu");
  }

  @Test
  void settingsDefaults() {
    Settings s = new Settings(env());
    assertThat(s.dataSpaceName).isEqualTo("Space");
    assertThat(s.callTimeout).isEqualTo(Duration.ofSeconds(10));
    assertThat(s.retryWaits).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));
    assertThat(s.expiryWorkingDays).isEqualTo(3);
    assertThat(s.fixedExpiry).isNull();
    assertThat(s.timeZone).isEqualTo(ZoneId.of("Europe/Brussels"));
    assertThat(s.auditRetention).isEqualTo(Period.ofYears(10));
    assertThat(s.bodyLimit).isEqualTo(16384);
    assertThat(s.maxAgents).isEqualTo(20);
    assertThat(s.allowedAgentSuffixes).containsExactly(".example");
    assertThat(s.blockedRanges).contains("127.0.0.0/8");
    assertThat(s.ownRanges).isEmpty();
    assertThat(s.testClock).isFalse();
    assertThat(s.migrationRequired).isTrue();
    assertThat(s.ownerUser).isEqualTo("offboarding_owner");
  }

  @Test
  void settingsOverrides() {
    MockEnvironment e = env().withProperty("OFFBOARDING_FORCED_REQUEST_EXPIRY", "PT2H")
        .withProperty("OFFBOARDING_RETRY_WAITS", "PT3S, ,PT4S").withProperty("OFFBOARDING_TEST_CLOCK", "true")
        .withProperty("OFFBOARDING_TIME_ZONE", "UTC").withProperty("OFFBOARDING_BODY_LIMIT", "10");
    Settings s = new Settings(e);
    assertThat(s.fixedExpiry).isEqualTo(Duration.ofHours(2));
    assertThat(s.retryWaits).containsExactly(Duration.ofSeconds(3), Duration.ofSeconds(4));
    assertThat(s.testClock).isTrue();
    assertThat(s.timeZone).isEqualTo(ZoneId.of("UTC"));
    assertThat(s.bodyLimit).isEqualTo(10);
  }

  @Test
  void settingsRequireNamedValues() {
    assertThatThrownBy(() -> new Settings(new MockEnvironment())).hasMessageContaining("OFFBOARDING_DATA_SPACE_NAME");
    assertThatThrownBy(() -> new Settings(env().withProperty("OFFBOARDING_AUTHORITY_NAME", "  ")))
        .hasMessageContaining("OFFBOARDING_AUTHORITY_NAME");
  }

  @Test
  void domainClockOffset() {
    DomainClock c = new DomainClock();
    Instant target = Instant.parse("2030-01-01T00:00:00Z");
    c.set(target);
    assertThat(Duration.between(target, c.now()).abs()).isLessThan(Duration.ofSeconds(5));
    c.reset();
    assertThat(Duration.between(Instant.now(), c.now()).abs()).isLessThan(Duration.ofSeconds(5));
  }

  @Test
  void jsonHelpers() {
    assertThat(Json.parse("{\"a\":\"b\"}").get("a").asString()).isEqualTo("b");
    assertThat(Json.tryParse("{bad")).isNull();
    assertThat(Json.tryParse(null)).isNull();
    assertThat(Json.tryParse("[1]").isArray()).isTrue();
    assertThat(Json.tryParse("{\"a\":1,\"a\":2}")).isNull();
    assertThat(Json.text(Json.parse("{\"a\":\"b\",\"n\":1}"), "a")).isEqualTo("b");
    assertThat(Json.text(Json.parse("{\"n\":1}"), "n")).isNull();
    assertThat(Json.text(null, "n")).isNull();
    assertThat(Json.text(Json.parse("{}"), "n")).isNull();
    assertThat(Json.write(Json.object().put("k", 1))).isEqualTo("{\"k\":1}");
    assertThat(Json.write(Json.array().add("x"))).isEqualTo("[\"x\"]");
    JsonNode n = Json.parse("{\"k\":null}");
    assertThat(n.get("k").isNull()).isTrue();
  }

  // ---- TokenValidator ----
  private static String token(KeyPair kp, String iss, Object aud, Date exp, Map<String, Object> extra, String sub)
      throws Exception {
    JWTClaimsSet.Builder b = new JWTClaimsSet.Builder().issuer(iss).audience(aud instanceof String s ? List.of(s)
        : List.of("other")).expirationTime(exp);
    if (sub != null) {
      b.subject(sub);
    }
    extra.forEach(b::claim);
    SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), b.build());
    jwt.sign(new RSASSASigner(kp.getPrivate()));
    return jwt.serialize();
  }

  @Test
  void tokenValidation() throws Exception {
    KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
    g.initialize(2048);
    KeyPair kp = g.generateKeyPair();
    KeyPair other = g.generateKeyPair();
    TokenValidator v = new TokenValidator(NimbusJwtDecoder.withPublicKey((RSAPublicKey) kp.getPublic()).build(),
        "iss", "aud", "offboarding-be");
    Date future = Date.from(Instant.now().plusSeconds(300));
    Map<String, Object> realm = Map.of("realm_access", Map.of("roles", List.of("IATTR_M")));
    Map<String, Object> client = Map.of("resource_access", Map.of("offboarding-be", Map.of("roles", List.of("IATTR_M"))));
    Map<String, Object> wrongClient = Map.of("resource_access", Map.of("x", Map.of("roles", List.of("IATTR_M"))));

    Caller c = v.validate("Bearer " + token(kp, "iss", "aud", future, realm, "u1"));
    assertThat(c.subject()).isEqualTo("u1");
    assertThat(c.operator()).isTrue();
    assertThat(v.validate("bearer " + token(kp, "iss", "aud", future, client, "u2")).operator()).isTrue();
    assertThat(v.validate("Bearer " + token(kp, "iss", "aud", future, wrongClient, "u3")).operator()).isFalse();
    assertThat(v.validate("Bearer " + token(kp, "iss", "aud", future, Map.of(), "u4")).operator()).isFalse();
    assertThat(v.validate("Bearer " + token(kp, "iss", "aud", future, Map.of("preferred_username", "pu"), null))
        .subject()).isEqualTo("pu");
    assertThat(v.validate("Bearer " + token(kp, "iss", "aud", future, Map.of(), null)).subject()).isEqualTo("unknown");

    assertThat(v.validate(null)).isNull();
    assertThat(v.validate("Basic abc")).isNull();
    assertThat(v.validate("Bearer ")).isNull();
    assertThat(v.validate("Bearer garbage")).isNull();
    assertThat(v.validate("Bearer " + token(other, "iss", "aud", future, realm, "u"))).isNull();
    assertThat(v.validate("Bearer " + token(kp, "bad", "aud", future, realm, "u"))).isNull();
    assertThat(v.validate("Bearer " + token(kp, "iss", 1, future, realm, "u"))).isNull();
    assertThat(v.validate("Bearer " + token(kp, "iss", "aud", Date.from(Instant.now().minusSeconds(5)), realm, "u")))
        .isNull();
  }
}
