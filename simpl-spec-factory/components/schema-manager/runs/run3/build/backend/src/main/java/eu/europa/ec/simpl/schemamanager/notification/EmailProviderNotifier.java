package eu.europa.ec.simpl.schemamanager.notification;

import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Sends the Provider e-mails of D25 on a bounded background executor, after the change is stored.
 * Only for resource description schemas and only when NOTIFICATION_ENABLED is true. A failure is
 * logged and never reaches the API answer.
 */
@Component
public class EmailProviderNotifier implements ProviderNotifier {

    private static final Logger LOG = LoggerFactory.getLogger(EmailProviderNotifier.class);

    private final ProviderDirectory directory;
    private final AppriseMailer mailer;
    private final Executor executor;
    private final boolean enabled;
    private final String followUp;
    private final Map<String, Counter> sent = new HashMap<>();
    private final Map<String, Counter> failed = new HashMap<>();

    public EmailProviderNotifier(
            ProviderDirectory directory,
            AppriseMailer mailer,
            @Qualifier("notificationExecutor") Executor executor,
            SchemaManagerProperties properties,
            MeterRegistry meterRegistry) {
        this.directory = directory;
        this.mailer = mailer;
        this.executor = executor;
        SchemaManagerProperties.Notification notification = properties.notification();
        this.enabled = notification.enabled() && notification.appriseEnabled();
        this.followUp = notification.followUpActions();
        for (String subject : List.of(
                ProviderEmail.SUBJECT_PUBLISHED, ProviderEmail.SUBJECT_VERSION, ProviderEmail.SUBJECT_REVOKED)) {
            sent.put(subject, counter(meterRegistry, subject, "success"));
            failed.put(subject, counter(meterRegistry, subject, "failure"));
        }
    }

    private static Counter counter(MeterRegistry registry, String subject, String outcome) {
        return Counter.builder("schema_manager_provider_emails")
                .description("Provider e-mails sent through Apprise")
                .tag("subject", subject)
                .tag("outcome", outcome)
                .register(registry);
    }

    @Override
    public void schemaCreated(Schema schema, Instant occurredAt) {
        List<ProviderEmail> emails = new ArrayList<>();
        emails.add(ProviderEmail.published(schema, occurredAt, followUp));
        if (schema.status() == SchemaStatus.REVOKED) {
            emails.add(ProviderEmail.revoked(schema, occurredAt));
        }
        submit(schema, emails);
    }

    @Override
    public void versionCreated(Schema schema, Instant occurredAt) {
        submit(schema, List.of(ProviderEmail.version(schema, occurredAt, followUp)));
    }

    @Override
    public void schemaRevoked(Schema schema, Instant occurredAt) {
        submit(schema, List.of(ProviderEmail.revoked(schema, occurredAt)));
    }

    private void submit(Schema schema, List<ProviderEmail> emails) {
        if (!enabled || schema.schemaType() != SchemaType.RESOURCE) {
            return;
        }
        Map<String, String> context = MDC.getCopyOfContextMap();
        try {
            executor.execute(() -> {
                if (context != null) {
                    MDC.setContextMap(context);
                }
                try {
                    send(emails);
                } finally {
                    MDC.clear();
                }
            });
        } catch (RuntimeException e) {
            LOG.error("Provider notification for schema {} was not queued", schema.name(), e);
        }
    }

    void send(List<ProviderEmail> emails) {
        List<String> recipients;
        try {
            recipients = directory.providerEmails();
        } catch (RuntimeException e) {
            LOG.error("Could not find the Providers to notify", e);
            emails.forEach(email -> failed.get(email.subject()).increment());
            return;
        }
        for (ProviderEmail email : emails) {
            int delivered = 0;
            for (String recipient : recipients) {
                try {
                    mailer.send(recipient, email);
                    sent.get(email.subject()).increment();
                    delivered++;
                } catch (RuntimeException e) {
                    failed.get(email.subject()).increment();
                    LOG.error("Could not send '{}' to a Provider", email.subject(), e);
                }
            }
            LOG.info("Sent '{}' to {} of {} Provider(s)", email.subject(), delivered, recipients.size());
        }
    }
}
