package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.offboarding.domain.AddressPolicy;
import eu.europa.ec.simpl.offboarding.support.TestPki;
import java.net.InetAddress;
import java.time.Duration;
import java.time.Period;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class ConfigTest {
    static Jwt jwt(Map<String, Object> claims) {
        Jwt.Builder b = Jwt.withTokenValue("t").header("alg", "none").subject("s");
        claims.forEach(b::claim);
        return b.build();
    }

    @Test
    void hasRole() {
        assertThat(SecurityConfig.hasRole(jwt(Map.of("realm_access", Map.of("roles", List.of("IATTR_M"))))))
                .isTrue();
        assertThat(SecurityConfig.hasRole(jwt(Map.of("realm_access", Map.of("roles", List.of("OTHER"))))))
                .isFalse();
        assertThat(SecurityConfig.hasRole(jwt(Map.of("realm_access", Map.of("roles", "IATTR_M")))))
                .isFalse();
        assertThat(SecurityConfig.hasRole(jwt(Map.of("realm_access", "x")))).isFalse();
        assertThat(SecurityConfig.hasRole(
                        jwt(Map.of("resource_access", Map.of("offboarding-be", Map.of("roles", List.of("IATTR_M")))))))
                .isTrue();
        assertThat(SecurityConfig.hasRole(
                        jwt(Map.of("resource_access", Map.of("other-client", Map.of("roles", List.of("IATTR_M")))))))
                .isFalse();
        assertThat(SecurityConfig.hasRole(
                        jwt(Map.of("resource_access", Map.of("offboarding-be", Map.of("roles", "x"))))))
                .isFalse();
        assertThat(SecurityConfig.hasRole(jwt(Map.of("other", 1)))).isFalse();
        var manager = SecurityConfig.operatorRole();
        Jwt good = jwt(Map.of("realm_access", Map.of("roles", List.of("IATTR_M"))));
        assertThat(manager.authorize(() -> new JwtAuthenticationToken(good), null)
                        .isGranted())
                .isTrue();
        assertThat(manager.authorize(() -> new TestingAuthenticationToken("u", "p"), null)
                        .isGranted())
                .isFalse();
    }

    static OffboardingProperties.AgentTls tls(String cert, List<String> blocked, List<String> own) {
        TestPki pki = TestPki.get();
        return new OffboardingProperties.AgentTls(
                cert, pki.file("client-key.pem"), pki.file("ca.pem"), List.of(".agents.test"), blocked, own, 443, "/p");
    }

    static OffboardingProperties props(OffboardingProperties.AgentTls tls) {
        return new OffboardingProperties(
                Duration.ofSeconds(1),
                List.of(Duration.ofSeconds(1)),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1),
                Duration.ofSeconds(1),
                5,
                Duration.ofSeconds(1),
                3,
                null,
                "UTC",
                Period.ofYears(1),
                "d",
                "a",
                "c",
                20,
                100,
                100,
                false,
                null,
                tls,
                null,
                "t");
    }

    @Test
    void agentTlsAndAddressPolicy() throws Exception {
        TestPki pki = TestPki.get();
        assertThat(ClientConfig.agentSslContext(tls(pki.file("client.pem"), null, null)))
                .isNotNull();
        assertThatThrownBy(() -> ClientConfig.agentSslContext(tls("/no/such/file.pem", null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("/no/such/file.pem");
        ClientConfig config = new ClientConfig();
        AddressPolicy defaults = config.addressPolicy(props(tls(pki.file("client.pem"), List.of(), null)));
        assertThat(defaults.addressAllowed(InetAddress.getByName("100.64.0.1"))).isFalse();
        AddressPolicy custom = config.addressPolicy(
                props(tls(pki.file("client.pem"), List.of("198.51.100.0/24"), List.of("192.0.2.0/24"))));
        assertThat(custom.addressAllowed(InetAddress.getByName("100.64.0.1"))).isTrue();
        assertThat(custom.addressAllowed(InetAddress.getByName("198.51.100.1"))).isFalse();
        assertThat(custom.addressAllowed(InetAddress.getByName("192.0.2.1"))).isFalse();
    }
}
