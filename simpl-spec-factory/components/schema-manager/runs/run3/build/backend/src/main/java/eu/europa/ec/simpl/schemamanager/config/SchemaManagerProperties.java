package eu.europa.ec.simpl.schemamanager.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the Schema Manager, all from the environment (MACH-07). The environment variable
 * names are mapped in application.yml.
 *
 * @param store the RDF store
 * @param vocabulary the Vocabulary Manager used by semantic validation
 * @param webhooks webhook delivery
 * @param notification Provider notification by e-mail
 * @param limits request limits
 */
@ConfigurationProperties(prefix = "schema-manager")
public record SchemaManagerProperties(
        Store store, Vocabulary vocabulary, Webhooks webhooks, Notification notification, Limits limits) {

    /**
     * The Fuseki store.
     *
     * @param url dataset URL, for example http://fuseki:3030/schemas
     * @param username basic auth user, may be empty
     * @param password basic auth password, may be empty
     * @param connectTimeout connect timeout
     * @param requestTimeout time limit of one store request
     */
    public record Store(
            @DefaultValue("http://localhost:3030/schemas") String url,
            @DefaultValue("") String username,
            @DefaultValue("") String password,
            @DefaultValue("2s") Duration connectTimeout,
            @DefaultValue("10s") Duration requestTimeout) {}

    /**
     * The Vocabulary Manager (D42).
     *
     * @param baseUrl base URL including the server path, for example http://vocabulary-manager/v1
     * @param internalVocabularyBase public base URL of internal vocabularies
     * @param connectTimeout connect timeout
     * @param requestTimeout time limit of one request
     */
    public record Vocabulary(
            @DefaultValue("http://localhost:8086/v1") String baseUrl,
            @DefaultValue("https://authority.example/vocabulary-manager") String internalVocabularyBase,
            @DefaultValue("2s") Duration connectTimeout,
            @DefaultValue("10s") Duration requestTimeout) {}

    /**
     * Webhook delivery (D24).
     *
     * @param connectTimeout connect timeout of one attempt
     * @param readTimeout read timeout of one attempt
     * @param maxAttempts attempts per delivery
     * @param initialBackoff wait before the second attempt
     * @param backoffMultiplier factor between waits
     * @param maxFailures failed deliveries after which a subscription is deleted
     */
    public record Webhooks(
            @DefaultValue("2s") Duration connectTimeout,
            @DefaultValue("30s") Duration readTimeout,
            @DefaultValue("3") int maxAttempts,
            @DefaultValue("1s") Duration initialBackoff,
            @DefaultValue("1.5") double backoffMultiplier,
            @DefaultValue("10") int maxFailures) {}

    /**
     * Provider notification (D25, D41).
     *
     * @param enabled NOTIFICATION_ENABLED
     * @param identityProviderBaseUrl IDENTITY_PROVIDER_BASE_URL, including /tier1/v2
     * @param authenticationProviderBaseUrl AUTHENTICATION_PROVIDER_BASE_URL, including /tier1/v2
     * @param appriseEnabled APPRISE_ENABLED
     * @param appriseBaseUrl APPRISE_BASE_URL
     * @param appriseMailUrl Apprise URL template of the e-mail service; {recipient} is replaced
     * @param followUpActions text of the follow-up actions line
     * @param participantPageSize page size when paging through participants
     * @param timeout time limit of one outgoing call
     */
    public record Notification(
            @DefaultValue("false") boolean enabled,
            @DefaultValue("http://localhost:8091/tier1/v2") String identityProviderBaseUrl,
            @DefaultValue("http://localhost:8092/tier1/v2") String authenticationProviderBaseUrl,
            @DefaultValue("false") boolean appriseEnabled,
            @DefaultValue("http://localhost:8000") String appriseBaseUrl,
            @DefaultValue("mailto://localhost:1025?from=schema-manager@simpl.local&to={recipient}")
                    String appriseMailUrl,
            @DefaultValue("Review the schema and align your resource descriptions with it in the Simpl-Open portal.")
                    String followUpActions,
            @DefaultValue("100") int participantPageSize,
            @DefaultValue("10s") Duration timeout) {}

    /**
     * Limits (NFR-04).
     *
     * @param maxPageSize largest pageSize accepted
     * @param maxTextLength largest title, description or changelog
     */
    public record Limits(@DefaultValue("1000") int maxPageSize, @DefaultValue("4000") int maxTextLength) {}
}
