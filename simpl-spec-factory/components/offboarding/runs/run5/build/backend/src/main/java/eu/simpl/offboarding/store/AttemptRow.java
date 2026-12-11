package eu.simpl.offboarding.store;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** One ended attempt as read from the store, with the outbox state of its e-mail. */
public record AttemptRow(UUID id, UUID participantId, String requestedBy, Instant requestedAt, String reason,
    JsonNode checks, JsonNode forcedRequest, Instant finishedAt, String result, String participantStatus,
    int revokedCredentials, int failedRevocations, List<String> disabledUserIds, int failedAccounts,
    boolean recovered, String interruptionReason, String outboxState) {}
