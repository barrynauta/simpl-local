package eu.simpl.onboarding.client;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.logging.TraceContext;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * E-mails through Apprise (D20 as amended O36): sent after the change is committed, retried with backoff,
 * then logged; a failed send never undoes the change. Addresses are not logged.
 */
@Component
public class Notifier {

    private static final Logger LOG = LoggerFactory.getLogger(Notifier.class);

    private final OnboardingProperties props;
    private final Http http;
    private final Executor executor;

    public Notifier(OnboardingProperties props, Http http, @Qualifier("workerExecutor") Executor executor) {
        this.props = props;
        this.http = http;
        this.executor = executor;
    }

    public void send(List<String> to, String subject, String body) {
        if (!props.notification().enabled() || to == null || to.isEmpty()) {
            return;
        }
        Runnable task = TraceContext.wrap(() -> to.forEach(address -> deliver(address, subject, body)));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    executor.execute(task);
                }
            });
        } else {
            executor.execute(task);
        }
    }

    void deliver(String address, String subject, String body) {
        String url = props.notification().mailUrl().replace("{to}", URLEncoder.encode(address, StandardCharsets.UTF_8));
        Map<String, Object> payload = Map.of("urls", url, "title", subject, "body", body, "format", "text");
        int attempts = Math.max(1, props.notification().maxAttempts());
        for (int i = 1; i <= attempts; i++) {
            try {
                http.client(props.notification().appriseUrl()).post().uri("/notify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(payload)
                        .retrieve()
                        .toBodilessEntity();
                LOG.atInfo().addKeyValue("attempt", i).log("E-mail sent");
                return;
            } catch (RuntimeException e) {
                LOG.atWarn().addKeyValue("attempt", i).addKeyValue("reason", e.getClass().getSimpleName()).setCause(e)
                        .log("E-mail not sent");
                if (i < attempts) {
                    try {
                        Thread.sleep(props.notification().backoff().toMillis() * i);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
        LOG.atError().addKeyValue("attempts", attempts).log("E-mail given up after retries");
    }
}
