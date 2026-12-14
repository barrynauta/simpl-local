package eu.europa.ec.simpl.offboarding.config;

import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * All durations, limits and neighbour addresses of the service (E107). Values come from the
 * OFFBOARDING_* environment variables with the spec's defaults.
 */
@ConfigurationProperties(prefix = "offboarding")
public class OffboardingProperties {

    /** Per-call time limit for one neighbour call. */
    private Duration callTimeout = Duration.ofSeconds(10);

    /** Retry waits for transient failures, in order. */
    private List<Duration> retryWaits = new ArrayList<>(List.of(Duration.ofSeconds(1), Duration.ofSeconds(2)));

    /** Deadline for the checks phase. */
    private Duration checksDeadline = Duration.ofSeconds(30);

    /** Deadline for the whole call. */
    private Duration callDeadline = Duration.ofSeconds(60);

    /** Per-participant lock TTL. */
    private Duration lockTtl = Duration.ofSeconds(120);

    /** Consecutive failures before a circuit breaker opens. */
    private int breakerFailures = 5;

    /** How long a circuit breaker stays open. */
    private Duration breakerOpen = Duration.ofSeconds(60);

    /** Working days before a forced request expires. */
    private int forcedRequestExpiryWorkingDays = 3;

    /** Optional fixed expiry for the short-expiry test backend (E107). */
    private Duration forcedRequestExpiry = null;

    /** Time zone of the governance authority agent. */
    private ZoneId timeZone = ZoneId.of("Europe/Brussels");

    private Duration expiryJobInterval = Duration.ofMinutes(1);
    private Duration recoveryJobInterval = Duration.ofMinutes(1);
    private Duration outboxRelayInterval = Duration.ofSeconds(5);
    private Duration auditRetention = Duration.ofDays(3650);

    /** Second database role for the retention job (E104, purge_attempts only). */
    private String retentionJdbcUrl;

    private String retentionUsername;
    private String retentionPassword;

    private String dataSpaceName = "Example Health Data Space";
    private String authorityName = "Example Governance Authority";
    private String authorityContact = "support@ga.example";

    /** Maximum request body size in bytes (16 KiB, Q103). */
    private long maxBodySize = 16384;

    /** Maximum agents asked in parallel per attempt (Q103). */
    private int maxAgentsPerAttempt = 20;

    /** Neighbour base URLs. */
    private String idpBaseUrl;

    private String catalogueBaseUrl;
    private String onboardingBaseUrl;
    private String usersRolesBaseUrl;

    /** Kafka topic for the outbox relay. */
    private String kafkaTopic = "notifications";

    /** Security: issuer and audience of the operator token. */
    private String issuerUri;

    /** JWKS URI for token signature validation (may differ from the issuer host inside the stack). */
    private String jwksUri;

    private String audience = "offboarding-be";

    /** Client id and secret for the service account and token exchange. */
    private String clientId;

    private String clientSecret;
    private String tokenUrl;

    /** Audience of the exchanged operator token for the Identity Provider credential calls (D150, E101). */
    private String idpAudience = "identity-provider";

    /** mTLS material for the outbound calls to participant agents. */
    private String clientKeystore;

    private String clientKeystorePassword;
    private String clientKeystoreType = "PKCS12";
    private String truststore;
    private String truststorePassword;
    private String truststoreType = "PKCS12";

    /** Allowed host name suffixes of the data space (never empty in production). */
    private List<String> allowedAgentSuffixes = new ArrayList<>();

    /** Whether the test clock endpoint is enabled. */
    private boolean testClock = false;

    public Duration getCallTimeout() {
        return callTimeout;
    }

    public void setCallTimeout(Duration callTimeout) {
        this.callTimeout = callTimeout;
    }

    public List<Duration> getRetryWaits() {
        return retryWaits;
    }

    public void setRetryWaits(List<Duration> retryWaits) {
        this.retryWaits = retryWaits;
    }

    public Duration getChecksDeadline() {
        return checksDeadline;
    }

    public void setChecksDeadline(Duration checksDeadline) {
        this.checksDeadline = checksDeadline;
    }

    public Duration getCallDeadline() {
        return callDeadline;
    }

    public void setCallDeadline(Duration callDeadline) {
        this.callDeadline = callDeadline;
    }

    public Duration getLockTtl() {
        return lockTtl;
    }

    public void setLockTtl(Duration lockTtl) {
        this.lockTtl = lockTtl;
    }

    public int getBreakerFailures() {
        return breakerFailures;
    }

    public void setBreakerFailures(int breakerFailures) {
        this.breakerFailures = breakerFailures;
    }

    public Duration getBreakerOpen() {
        return breakerOpen;
    }

    public void setBreakerOpen(Duration breakerOpen) {
        this.breakerOpen = breakerOpen;
    }

    public int getForcedRequestExpiryWorkingDays() {
        return forcedRequestExpiryWorkingDays;
    }

    public void setForcedRequestExpiryWorkingDays(int forcedRequestExpiryWorkingDays) {
        this.forcedRequestExpiryWorkingDays = forcedRequestExpiryWorkingDays;
    }

    public Duration getForcedRequestExpiry() {
        return forcedRequestExpiry;
    }

    public void setForcedRequestExpiry(Duration forcedRequestExpiry) {
        this.forcedRequestExpiry = forcedRequestExpiry;
    }

    public ZoneId getTimeZone() {
        return timeZone;
    }

    public void setTimeZone(ZoneId timeZone) {
        this.timeZone = timeZone;
    }

    public Duration getExpiryJobInterval() {
        return expiryJobInterval;
    }

    public void setExpiryJobInterval(Duration expiryJobInterval) {
        this.expiryJobInterval = expiryJobInterval;
    }

    public Duration getRecoveryJobInterval() {
        return recoveryJobInterval;
    }

    public void setRecoveryJobInterval(Duration recoveryJobInterval) {
        this.recoveryJobInterval = recoveryJobInterval;
    }

    public Duration getOutboxRelayInterval() {
        return outboxRelayInterval;
    }

    public void setOutboxRelayInterval(Duration outboxRelayInterval) {
        this.outboxRelayInterval = outboxRelayInterval;
    }

    public Duration getAuditRetention() {
        return auditRetention;
    }

    public void setAuditRetention(Duration auditRetention) {
        this.auditRetention = auditRetention;
    }

    public String getRetentionJdbcUrl() {
        return retentionJdbcUrl;
    }

    public void setRetentionJdbcUrl(String retentionJdbcUrl) {
        this.retentionJdbcUrl = retentionJdbcUrl;
    }

    public String getRetentionUsername() {
        return retentionUsername;
    }

    public void setRetentionUsername(String retentionUsername) {
        this.retentionUsername = retentionUsername;
    }

    public String getRetentionPassword() {
        return retentionPassword;
    }

    public void setRetentionPassword(String retentionPassword) {
        this.retentionPassword = retentionPassword;
    }

    public String getDataSpaceName() {
        return dataSpaceName;
    }

    public void setDataSpaceName(String dataSpaceName) {
        this.dataSpaceName = dataSpaceName;
    }

    public String getAuthorityName() {
        return authorityName;
    }

    public void setAuthorityName(String authorityName) {
        this.authorityName = authorityName;
    }

    public String getAuthorityContact() {
        return authorityContact;
    }

    public void setAuthorityContact(String authorityContact) {
        this.authorityContact = authorityContact;
    }

    public long getMaxBodySize() {
        return maxBodySize;
    }

    public void setMaxBodySize(long maxBodySize) {
        this.maxBodySize = maxBodySize;
    }

    public int getMaxAgentsPerAttempt() {
        return maxAgentsPerAttempt;
    }

    public void setMaxAgentsPerAttempt(int maxAgentsPerAttempt) {
        this.maxAgentsPerAttempt = maxAgentsPerAttempt;
    }

    public String getIdpBaseUrl() {
        return idpBaseUrl;
    }

    public void setIdpBaseUrl(String idpBaseUrl) {
        this.idpBaseUrl = idpBaseUrl;
    }

    public String getCatalogueBaseUrl() {
        return catalogueBaseUrl;
    }

    public void setCatalogueBaseUrl(String catalogueBaseUrl) {
        this.catalogueBaseUrl = catalogueBaseUrl;
    }

    public String getOnboardingBaseUrl() {
        return onboardingBaseUrl;
    }

    public void setOnboardingBaseUrl(String onboardingBaseUrl) {
        this.onboardingBaseUrl = onboardingBaseUrl;
    }

    public String getUsersRolesBaseUrl() {
        return usersRolesBaseUrl;
    }

    public void setUsersRolesBaseUrl(String usersRolesBaseUrl) {
        this.usersRolesBaseUrl = usersRolesBaseUrl;
    }

    public String getKafkaTopic() {
        return kafkaTopic;
    }

    public void setKafkaTopic(String kafkaTopic) {
        this.kafkaTopic = kafkaTopic;
    }

    public String getIssuerUri() {
        return issuerUri;
    }

    public void setIssuerUri(String issuerUri) {
        this.issuerUri = issuerUri;
    }

    public String getJwksUri() {
        return jwksUri;
    }

    public void setJwksUri(String jwksUri) {
        this.jwksUri = jwksUri;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getTokenUrl() {
        return tokenUrl;
    }

    public void setTokenUrl(String tokenUrl) {
        this.tokenUrl = tokenUrl;
    }

    public String getIdpAudience() {
        return idpAudience;
    }

    public void setIdpAudience(String idpAudience) {
        this.idpAudience = idpAudience;
    }

    public String getClientKeystore() {
        return clientKeystore;
    }

    public void setClientKeystore(String clientKeystore) {
        this.clientKeystore = clientKeystore;
    }

    public String getClientKeystorePassword() {
        return clientKeystorePassword;
    }

    public void setClientKeystorePassword(String clientKeystorePassword) {
        this.clientKeystorePassword = clientKeystorePassword;
    }

    public String getClientKeystoreType() {
        return clientKeystoreType;
    }

    public void setClientKeystoreType(String clientKeystoreType) {
        this.clientKeystoreType = clientKeystoreType;
    }

    public String getTruststore() {
        return truststore;
    }

    public void setTruststore(String truststore) {
        this.truststore = truststore;
    }

    public String getTruststorePassword() {
        return truststorePassword;
    }

    public void setTruststorePassword(String truststorePassword) {
        this.truststorePassword = truststorePassword;
    }

    public String getTruststoreType() {
        return truststoreType;
    }

    public void setTruststoreType(String truststoreType) {
        this.truststoreType = truststoreType;
    }

    public List<String> getAllowedAgentSuffixes() {
        return allowedAgentSuffixes;
    }

    public void setAllowedAgentSuffixes(List<String> allowedAgentSuffixes) {
        this.allowedAgentSuffixes = allowedAgentSuffixes;
    }

    public boolean isTestClock() {
        return testClock;
    }

    public void setTestClock(boolean testClock) {
        this.testClock = testClock;
    }
}
