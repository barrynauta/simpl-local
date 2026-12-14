package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class OffboardingPropertiesTest {

    @Test
    void exposesSpecDefaults() {
        OffboardingProperties props = new OffboardingProperties();

        assertThat(props.getCallTimeout()).isEqualTo(Duration.ofSeconds(10));
        assertThat(props.getRetryWaits()).containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2));
        assertThat(props.getChecksDeadline()).isEqualTo(Duration.ofSeconds(30));
        assertThat(props.getCallDeadline()).isEqualTo(Duration.ofSeconds(60));
        assertThat(props.getLockTtl()).isEqualTo(Duration.ofSeconds(120));
        assertThat(props.getBreakerFailures()).isEqualTo(5);
        assertThat(props.getBreakerOpen()).isEqualTo(Duration.ofSeconds(60));
        assertThat(props.getForcedRequestExpiryWorkingDays()).isEqualTo(3);
        assertThat(props.getForcedRequestExpiry()).isNull();
        assertThat(props.getTimeZone()).isEqualTo(ZoneId.of("Europe/Brussels"));
        assertThat(props.getExpiryJobInterval()).isEqualTo(Duration.ofMinutes(1));
        assertThat(props.getRecoveryJobInterval()).isEqualTo(Duration.ofMinutes(1));
        assertThat(props.getOutboxRelayInterval()).isEqualTo(Duration.ofSeconds(5));
        assertThat(props.getAuditRetention()).isEqualTo(Duration.ofDays(3650));
        assertThat(props.getDataSpaceName()).isEqualTo("Example Health Data Space");
        assertThat(props.getAuthorityName()).isEqualTo("Example Governance Authority");
        assertThat(props.getAuthorityContact()).isEqualTo("support@ga.example");
        assertThat(props.getMaxBodySize()).isEqualTo(16384L);
        assertThat(props.getMaxAgentsPerAttempt()).isEqualTo(20);
        assertThat(props.getKafkaTopic()).isEqualTo("notifications");
        assertThat(props.getAudience()).isEqualTo("offboarding-be");
        assertThat(props.getClientKeystoreType()).isEqualTo("PKCS12");
        assertThat(props.getTruststoreType()).isEqualTo("PKCS12");
        assertThat(props.getAllowedAgentSuffixes()).isEmpty();
        assertThat(props.isTestClock()).isFalse();

        assertThat(props.getRetentionJdbcUrl()).isNull();
        assertThat(props.getRetentionUsername()).isNull();
        assertThat(props.getRetentionPassword()).isNull();
        assertThat(props.getIdpBaseUrl()).isNull();
        assertThat(props.getCatalogueBaseUrl()).isNull();
        assertThat(props.getOnboardingBaseUrl()).isNull();
        assertThat(props.getUsersRolesBaseUrl()).isNull();
        assertThat(props.getIssuerUri()).isNull();
        assertThat(props.getJwksUri()).isNull();
        assertThat(props.getClientId()).isNull();
        assertThat(props.getClientSecret()).isNull();
        assertThat(props.getTokenUrl()).isNull();
        assertThat(props.getClientKeystore()).isNull();
        assertThat(props.getClientKeystorePassword()).isNull();
        assertThat(props.getTruststore()).isNull();
        assertThat(props.getTruststorePassword()).isNull();
    }

    @Test
    void settersRoundTripEveryField() {
        OffboardingProperties props = new OffboardingProperties();

        props.setCallTimeout(Duration.ofSeconds(1));
        props.setRetryWaits(List.of(Duration.ofMillis(100)));
        props.setChecksDeadline(Duration.ofSeconds(2));
        props.setCallDeadline(Duration.ofSeconds(3));
        props.setLockTtl(Duration.ofSeconds(4));
        props.setBreakerFailures(7);
        props.setBreakerOpen(Duration.ofSeconds(8));
        props.setForcedRequestExpiryWorkingDays(9);
        props.setForcedRequestExpiry(Duration.ofHours(1));
        props.setTimeZone(ZoneId.of("UTC"));
        props.setExpiryJobInterval(Duration.ofMinutes(2));
        props.setRecoveryJobInterval(Duration.ofMinutes(3));
        props.setOutboxRelayInterval(Duration.ofSeconds(9));
        props.setAuditRetention(Duration.ofDays(30));
        props.setRetentionJdbcUrl("jdbc:postgresql://db/retention");
        props.setRetentionUsername("retention-user");
        props.setRetentionPassword("retention-password");
        props.setDataSpaceName("Data Space");
        props.setAuthorityName("Authority");
        props.setAuthorityContact("contact@ga.example");
        props.setMaxBodySize(32768L);
        props.setMaxAgentsPerAttempt(40);
        props.setIdpBaseUrl("https://idp.example");
        props.setCatalogueBaseUrl("https://catalogue.example");
        props.setOnboardingBaseUrl("https://onboarding.example");
        props.setUsersRolesBaseUrl("https://usersroles.example");
        props.setKafkaTopic("topic");
        props.setIssuerUri("https://issuer.example");
        props.setJwksUri("https://jwks.example");
        props.setAudience("aud");
        props.setClientId("client");
        props.setClientSecret("secret");
        props.setTokenUrl("https://token.example");
        props.setClientKeystore("/keystore.p12");
        props.setClientKeystorePassword("ks-pass");
        props.setClientKeystoreType("JKS");
        props.setTruststore("/truststore.p12");
        props.setTruststorePassword("ts-pass");
        props.setTruststoreType("JKS");
        props.setAllowedAgentSuffixes(List.of("agents.example", "node.example"));
        props.setTestClock(true);

        assertThat(props.getCallTimeout()).isEqualTo(Duration.ofSeconds(1));
        assertThat(props.getRetryWaits()).containsExactly(Duration.ofMillis(100));
        assertThat(props.getChecksDeadline()).isEqualTo(Duration.ofSeconds(2));
        assertThat(props.getCallDeadline()).isEqualTo(Duration.ofSeconds(3));
        assertThat(props.getLockTtl()).isEqualTo(Duration.ofSeconds(4));
        assertThat(props.getBreakerFailures()).isEqualTo(7);
        assertThat(props.getBreakerOpen()).isEqualTo(Duration.ofSeconds(8));
        assertThat(props.getForcedRequestExpiryWorkingDays()).isEqualTo(9);
        assertThat(props.getForcedRequestExpiry()).isEqualTo(Duration.ofHours(1));
        assertThat(props.getTimeZone()).isEqualTo(ZoneId.of("UTC"));
        assertThat(props.getExpiryJobInterval()).isEqualTo(Duration.ofMinutes(2));
        assertThat(props.getRecoveryJobInterval()).isEqualTo(Duration.ofMinutes(3));
        assertThat(props.getOutboxRelayInterval()).isEqualTo(Duration.ofSeconds(9));
        assertThat(props.getAuditRetention()).isEqualTo(Duration.ofDays(30));
        assertThat(props.getRetentionJdbcUrl()).isEqualTo("jdbc:postgresql://db/retention");
        assertThat(props.getRetentionUsername()).isEqualTo("retention-user");
        assertThat(props.getRetentionPassword()).isEqualTo("retention-password");
        assertThat(props.getDataSpaceName()).isEqualTo("Data Space");
        assertThat(props.getAuthorityName()).isEqualTo("Authority");
        assertThat(props.getAuthorityContact()).isEqualTo("contact@ga.example");
        assertThat(props.getMaxBodySize()).isEqualTo(32768L);
        assertThat(props.getMaxAgentsPerAttempt()).isEqualTo(40);
        assertThat(props.getIdpBaseUrl()).isEqualTo("https://idp.example");
        assertThat(props.getCatalogueBaseUrl()).isEqualTo("https://catalogue.example");
        assertThat(props.getOnboardingBaseUrl()).isEqualTo("https://onboarding.example");
        assertThat(props.getUsersRolesBaseUrl()).isEqualTo("https://usersroles.example");
        assertThat(props.getKafkaTopic()).isEqualTo("topic");
        assertThat(props.getIssuerUri()).isEqualTo("https://issuer.example");
        assertThat(props.getJwksUri()).isEqualTo("https://jwks.example");
        assertThat(props.getAudience()).isEqualTo("aud");
        assertThat(props.getClientId()).isEqualTo("client");
        assertThat(props.getClientSecret()).isEqualTo("secret");
        assertThat(props.getTokenUrl()).isEqualTo("https://token.example");
        assertThat(props.getClientKeystore()).isEqualTo("/keystore.p12");
        assertThat(props.getClientKeystorePassword()).isEqualTo("ks-pass");
        assertThat(props.getClientKeystoreType()).isEqualTo("JKS");
        assertThat(props.getTruststore()).isEqualTo("/truststore.p12");
        assertThat(props.getTruststorePassword()).isEqualTo("ts-pass");
        assertThat(props.getTruststoreType()).isEqualTo("JKS");
        assertThat(props.getAllowedAgentSuffixes()).containsExactly("agents.example", "node.example");
        assertThat(props.isTestClock()).isTrue();
    }
}
