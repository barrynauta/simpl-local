package eu.europa.ec.simpl.schemamanager.notification;

import eu.europa.ec.simpl.schemamanager.config.CorrelationId;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Provider notification (D25): one e-mail per event to every Provider, for resource description
 * schemas only, when enabled, asynchronously after the change is stored. A failure is logged and
 * never changes the API response.
 */
public class ProviderNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(ProviderNotifier.class);

    private final boolean enabled;
    private final ParticipantDirectory directory;
    private final NotificationChannel channel;
    private final Executor executor;
    private final String followUp;

    /**
     * @param enabled NOTIFICATION_ENABLED
     * @param directory finds the Providers
     * @param channel sends one e-mail
     * @param executor bounded executor for the asynchronous sending
     * @param followUp the follow-up actions text
     */
    public ProviderNotifier(
            boolean enabled,
            ParticipantDirectory directory,
            NotificationChannel channel,
            Executor executor,
            String followUp) {
        this.enabled = enabled;
        this.directory = directory;
        this.channel = channel;
        this.executor = executor;
        this.followUp = followUp;
    }

    /**
     * A new schema: 'SIMPL New Schema Published', followed by 'SIMPL Schema Revoked' when it was
     * stored as REVOKED (D7, D25).
     *
     * @param schema the new schema
     * @param version its first version
     */
    public void schemaCreated(Schema schema, SchemaVersion version) {
        if (!applies(schema)) {
            return;
        }
        Instant at = schema.created();
        List<ProviderMessages.Message> messages = schema.status() == SchemaStatus.REVOKED
                ? List.of(
                        ProviderMessages.newSchema(schema, version, at, followUp),
                        ProviderMessages.revoked(schema, at, followUp))
                : List.of(ProviderMessages.newSchema(schema, version, at, followUp));
        sendLater(schema, messages);
    }

    /**
     * A new version, whatever the status of the schema (D25).
     *
     * @param schema the schema after the new version
     * @param version the new version
     */
    public void versionCreated(Schema schema, SchemaVersion version) {
        if (applies(schema)) {
            sendLater(schema, List.of(ProviderMessages.newVersion(schema, version, version.created(), followUp)));
        }
    }

    /**
     * A schema revoked with PATCH.
     *
     * @param schema the revoked schema
     */
    public void schemaRevoked(Schema schema) {
        if (applies(schema)) {
            sendLater(schema, List.of(ProviderMessages.revoked(schema, schema.modified(), followUp)));
        }
    }

    private boolean applies(Schema schema) {
        return enabled && schema.schemaType() == SchemaType.RESOURCE;
    }

    private void sendLater(Schema schema, List<ProviderMessages.Message> messages) {
        String correlationId = MDC.get(CorrelationId.MDC_KEY);
        try {
            executor.execute(() -> {
                if (correlationId != null) {
                    MDC.put(CorrelationId.MDC_KEY, correlationId);
                }
                try {
                    send(schema, messages);
                } finally {
                    MDC.remove(CorrelationId.MDC_KEY);
                }
            });
        } catch (RejectedExecutionException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("schemaName", schema.name())
                    .log("Provider notification queue is full; the e-mails are not sent");
        }
    }

    void send(Schema schema, List<ProviderMessages.Message> messages) {
        List<String> recipients;
        try {
            recipients = directory.providerEmails();
        } catch (RuntimeException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("schemaName", schema.name())
                    .log("Could not find the Providers; the e-mails are not sent");
            return;
        }
        for (ProviderMessages.Message message : messages) {
            for (String recipient : recipients) {
                try {
                    channel.send(recipient, message);
                    LOG.atInfo()
                            .addKeyValue("schemaName", schema.name())
                            .addKeyValue("subject", message.subject())
                            .log("Provider notification sent");
                } catch (RuntimeException e) {
                    LOG.atWarn()
                            .addKeyValue("schemaName", schema.name())
                            .addKeyValue("subject", message.subject())
                            .addKeyValue("reason", e.getMessage())
                            .log("Provider notification not sent");
                }
            }
        }
    }
}
