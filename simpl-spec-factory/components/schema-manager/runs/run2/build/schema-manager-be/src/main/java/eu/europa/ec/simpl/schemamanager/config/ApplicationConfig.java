package eu.europa.ec.simpl.schemamanager.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.events.RestWebhookSender;
import eu.europa.ec.simpl.schemamanager.events.SchemaEventPublisher;
import eu.europa.ec.simpl.schemamanager.events.WebhookSender;
import eu.europa.ec.simpl.schemamanager.notification.AppriseNotificationChannel;
import eu.europa.ec.simpl.schemamanager.notification.HttpParticipantDirectory;
import eu.europa.ec.simpl.schemamanager.notification.NotificationChannel;
import eu.europa.ec.simpl.schemamanager.notification.ParticipantDirectory;
import eu.europa.ec.simpl.schemamanager.notification.ProviderNotifier;
import eu.europa.ec.simpl.schemamanager.service.SchemaService;
import eu.europa.ec.simpl.schemamanager.service.WebhookService;
import eu.europa.ec.simpl.schemamanager.service.WriteLock;
import eu.europa.ec.simpl.schemamanager.store.FusekiClient;
import eu.europa.ec.simpl.schemamanager.store.FusekiSchemaRepository;
import eu.europa.ec.simpl.schemamanager.store.FusekiWebhookRepository;
import eu.europa.ec.simpl.schemamanager.store.SchemaRepository;
import eu.europa.ec.simpl.schemamanager.store.WebhookRepository;
import eu.europa.ec.simpl.schemamanager.validation.SchemaDefinitionValidator;
import eu.europa.ec.simpl.schemamanager.validation.SdkSemanticValidator;
import eu.europa.ec.simpl.schemamanager.validation.SemanticValidator;
import eu.europa.ec.simpl.schemamanager.validation.UploadCheck;
import eu.europa.ec.simpl.semantic.validation.SemanticValidationService;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationOptions;
import eu.europa.ec.simpl.semantic.validation.namespace.SemanticNamespaceSettings;
import eu.europa.ec.simpl.semantic.validation.vocabulary.VocabularyManagerSemanticReferenceResolver;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Clock;
import org.apache.tika.Tika;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.web.client.RestClient;

/** Wiring of the Schema Manager: every collaborator is injected through its interface (CODE-11, CODE-12). */
@Configuration
@EnableConfigurationProperties(SchemaManagerProperties.class)
public class ApplicationConfig {

    /** @return the system clock in UTC */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** @return the Tika facade for media type detection */
    @Bean
    public Tika tika() {
        return new Tika();
    }

    /**
     * @return the correlation id filter, first in the chain
     */
    @Bean
    public FilterRegistrationBean<CorrelationId> correlationIdFilter() {
        FilterRegistrationBean<CorrelationId> registration = new FilterRegistrationBean<>(new CorrelationId());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * @param properties settings
     * @return the Fuseki client
     */
    @Bean
    public FusekiClient fusekiClient(SchemaManagerProperties properties) {
        SchemaManagerProperties.Store store = properties.store();
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(store.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new FusekiClient(store.url(), httpClient, store.queryTimeout());
    }

    /**
     * @param client Fuseki client
     * @param objectMapper JSON mapper
     * @return the schema store
     */
    @Bean
    public SchemaRepository schemaRepository(FusekiClient client, ObjectMapper objectMapper) {
        return new FusekiSchemaRepository(client, objectMapper);
    }

    /**
     * @param client Fuseki client
     * @return the webhook store
     */
    @Bean
    public WebhookRepository webhookRepository(FusekiClient client) {
        return new FusekiWebhookRepository(client);
    }

    /**
     * @param properties settings
     * @return the semantic validator on the simpl-semantic-validation-sdk
     */
    @Bean
    public SemanticValidator semanticValidator(SchemaManagerProperties properties) {
        SchemaManagerProperties.Vocabulary vocabulary = properties.vocabulary();
        SemanticNamespaceSettings settings = new SemanticNamespaceSettings(
                vocabulary.publicBaseUrl(), SemanticNamespaceSettings.defaults().standardNamespaceAllowlist());
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(vocabulary.requestTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        VocabularyManagerSemanticReferenceResolver resolver = new VocabularyManagerSemanticReferenceResolver(
                URI.create(vocabulary.baseUrl()), settings, httpClient, vocabulary.requestTimeout());
        SemanticValidationOptions defaults = SemanticValidationOptions.defaults();
        SemanticValidationOptions options = new SemanticValidationOptions(
                defaults.owlReasonerEnabled(),
                defaults.owlReasonerMaxInputStatements(),
                settings,
                defaults.externalTermValidationEnabled());
        return new SdkSemanticValidator(new SemanticValidationService(), options, resolver);
    }

    /**
     * @param properties settings
     * @return the write lock
     */
    @Bean
    public WriteLock writeLock(SchemaManagerProperties properties) {
        return new WriteLock(properties.store().writeLockTimeout());
    }

    /**
     * @param properties settings
     * @param builder Spring's RestClient builder
     * @return the sender of webhook calls
     */
    @Bean
    public WebhookSender webhookSender(SchemaManagerProperties properties, RestClient.Builder builder) {
        SchemaManagerProperties.Webhook webhook = properties.webhook();
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(webhook.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(webhook.readTimeout());
        // Buffered, so the body goes out with Content-Length: some receivers (and Apprise) refuse chunked bodies.
        return new RestWebhookSender(builder.clone()
                .requestFactory(new BufferingClientHttpRequestFactory(factory))
                .build());
    }

    /**
     * @param properties settings
     * @param webhooks webhook store
     * @param sender webhook sender
     * @return the event publisher
     */
    @Bean
    public SchemaEventPublisher schemaEventPublisher(
            SchemaManagerProperties properties,
            WebhookRepository webhooks,
            WebhookSender sender,
            ThreadPoolTaskExecutor webhookExecutor) {
        SchemaManagerProperties.Webhook webhook = properties.webhook();
        RetryTemplate retry = RetryTemplate.builder()
                .maxAttempts(webhook.maxAttempts())
                .exponentialBackoff(webhook.initialBackoff().toMillis(), webhook.backoffMultiplier(), 60_000L)
                .retryOn(RuntimeException.class)
                .build();
        return new SchemaEventPublisher(webhooks, sender, retry, webhook.maxFailures(), webhookExecutor);
    }

    /** @return the bounded executor that delivers one event to its subscribers in parallel (NFR-05) */
    @Bean(destroyMethod = "shutdown")
    public ThreadPoolTaskExecutor webhookExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setThreadNamePrefix("webhook-");
        executor.setCorePoolSize(16);
        executor.setMaxPoolSize(16);
        executor.setQueueCapacity(WebhookRepository.MAX_SUBSCRIPTIONS);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }

    /** @return the bounded executor of the Provider e-mails (NFR-05) */
    @Bean(destroyMethod = "shutdown")
    public ThreadPoolTaskExecutor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("notify-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }

    /**
     * @param properties settings
     * @param builder Spring's RestClient builder
     * @return the participant directory on the Identity and Authentication Providers
     */
    @Bean
    public ParticipantDirectory participantDirectory(SchemaManagerProperties properties, RestClient.Builder builder) {
        SchemaManagerProperties.Notification notification = properties.notification();
        JdkClientHttpRequestFactory factory = timedFactory(notification);
        return new HttpParticipantDirectory(
                builder.clone()
                        .requestFactory(factory)
                        .baseUrl(notification.identityProviderBaseUrl())
                        .build(),
                builder.clone()
                        .requestFactory(factory)
                        .baseUrl(notification.authenticationProviderBaseUrl())
                        .build(),
                100,
                100);
    }

    /**
     * @param properties settings
     * @param builder Spring's RestClient builder
     * @return the e-mail channel: Apprise when enabled, else a channel that only logs
     */
    @Bean
    public NotificationChannel notificationChannel(SchemaManagerProperties properties, RestClient.Builder builder) {
        SchemaManagerProperties.Notification notification = properties.notification();
        if (!notification.appriseEnabled()) {
            return (recipient, message) -> LoggerFactory.getLogger(NotificationChannel.class)
                    .atInfo()
                    .addKeyValue("subject", message.subject())
                    .log("Apprise is disabled; the Provider e-mail is only logged");
        }
        return new AppriseNotificationChannel(
                builder.clone()
                        .requestFactory(new BufferingClientHttpRequestFactory(timedFactory(notification)))
                        .baseUrl(notification.appriseBaseUrl())
                        .build(),
                notification.appriseTarget());
    }

    /**
     * @param properties settings
     * @param directory participant directory
     * @param channel e-mail channel
     * @param notificationExecutor executor
     * @return the Provider notifier
     */
    @Bean
    public ProviderNotifier providerNotifier(
            SchemaManagerProperties properties,
            ParticipantDirectory directory,
            NotificationChannel channel,
            ThreadPoolTaskExecutor notificationExecutor) {
        SchemaManagerProperties.Notification notification = properties.notification();
        return new ProviderNotifier(
                notification.enabled(), directory, channel, notificationExecutor, notification.followUp());
    }

    /**
     * @param repository schema store
     * @param uploadCheck upload check
     * @param validator schema validator
     * @param publisher event publisher
     * @param notifier Provider notifier
     * @param writeLock write lock
     * @param clock clock
     * @return the schema service
     */
    @Bean
    public SchemaService schemaService(
            SchemaRepository repository,
            UploadCheck uploadCheck,
            SchemaDefinitionValidator validator,
            SchemaEventPublisher publisher,
            ProviderNotifier notifier,
            WriteLock writeLock,
            Clock clock) {
        return new SchemaService(repository, uploadCheck, validator, publisher, notifier, writeLock, clock);
    }

    /**
     * @param repository webhook store
     * @param writeLock write lock
     * @return the webhook service
     */
    @Bean
    public WebhookService webhookService(WebhookRepository repository, WriteLock writeLock) {
        return new WebhookService(repository, writeLock);
    }

    private static JdkClientHttpRequestFactory timedFactory(SchemaManagerProperties.Notification notification) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(notification.requestTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(notification.requestTimeout());
        return factory;
    }
}
