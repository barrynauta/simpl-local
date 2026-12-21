package eu.simpl.contract.manager.store;

import eu.simpl.contract.manager.domain.TaskType;
import java.time.Instant;

/** Work that runs after a commit: validation, Provider signing, connector notification, email (outbox). */
public record Task(
        long id,
        TaskType type,
        String contractNegotiationId,
        String payload,
        int attempts,
        String correlationId,
        Instant createdAt) {}
