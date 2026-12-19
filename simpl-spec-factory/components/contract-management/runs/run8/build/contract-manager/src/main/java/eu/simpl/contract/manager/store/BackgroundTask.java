package eu.simpl.contract.manager.store;

import java.time.Instant;

/**
 * Work that runs after a commit (D13, D16, D20, D41).
 *
 * @param id task id
 * @param kind what to do
 * @param contractNegotiationId the usage contract
 * @param payload JSON payload
 * @param correlationId correlation id of the request that created it (E7)
 * @param traceParent W3C traceparent of the request that created it (Q7)
 * @param attempts tries made so far
 * @param createdAt creation time
 */
public record BackgroundTask(
        long id,
        TaskKind kind,
        String contractNegotiationId,
        String payload,
        String correlationId,
        String traceParent,
        int attempts,
        Instant createdAt) {}
