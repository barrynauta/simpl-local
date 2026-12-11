package eu.europa.ec.simpl.schemamanager.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the Schema Manager; every value comes from the environment (MACH-07), see
 * application.yml for the variable names and defaults.
 *
 * @param store the Fuseki store
 * @param security token validation
 * @param vocabulary the Vocabulary Manager
 * @param notification Provider e-mails
 * @param webhook schema event delivery
 * @param limits request limits
 */
@ConfigurationProperties(prefix = "schema-manager")
public record SchemaManagerProperties(
        Store store,
        Security security,
        Vocabulary vocabulary,
        Notification notification,
        Webhook webhook,
        Limits limits) {

    /**
     * @param url dataset URL
     * @param connectTimeout connect timeout
     * @param queryTimeout query time limit
     * @param writeLockTimeout longest wait for the write lock
     */
    public record Store(String url, Duration connectTimeout, Duration queryTimeout, Duration writeLockTimeout) {}

    /**
     * @param jwkSetUri JWKS of the identity provider
     * @param issuer expected token issuer
     * @param audience expected token audience
     */
    public record Security(String jwkSetUri, String issuer, String audience) {}

    /**
     * @param baseUrl Vocabulary Manager base URL (VOCABULARY_MANAGER_BASE_URL)
     * @param publicBaseUrl public base URL of internal vocabularies; namespaces under {publicBaseUrl}/content are internal
     * @param requestTimeout time limit of one Vocabulary Manager call
     */
    public record Vocabulary(String baseUrl, String publicBaseUrl, Duration requestTimeout) {}

    /**
     * @param enabled NOTIFICATION_ENABLED
     * @param appriseEnabled APPRISE_ENABLED
     * @param appriseBaseUrl APPRISE_BASE_URL
     * @param appriseTarget Apprise URL template with {email}
     * @param identityProviderBaseUrl IDENTITY_PROVIDER_BASE_URL
     * @param authenticationProviderBaseUrl AUTHENTICATION_PROVIDER_BASE_URL
     * @param followUp follow-up actions text of the e-mails
     * @param requestTimeout time limit of one call
     */
    public record Notification(
            boolean enabled,
            boolean appriseEnabled,
            String appriseBaseUrl,
            String appriseTarget,
            String identityProviderBaseUrl,
            String authenticationProviderBaseUrl,
            String followUp,
            Duration requestTimeout) {}

    /**
     * @param maxAttempts attempts per delivery
     * @param initialBackoff first wait
     * @param backoffMultiplier backoff factor
     * @param connectTimeout connect timeout
     * @param readTimeout read timeout
     * @param maxFailures failed deliveries after which a subscription is deleted
     */
    public record Webhook(
            int maxAttempts,
            Duration initialBackoff,
            double backoffMultiplier,
            Duration connectTimeout,
            Duration readTimeout,
            int maxFailures) {}

    /**
     * @param maxPageSize largest page size; a larger value is lowered to it
     * @param maxTextLength longest title, description or changelog
     */
    public record Limits(int maxPageSize, int maxTextLength) {}
}
