package eu.europa.ec.simpl.offboarding.store;

import java.util.UUID;

/** An e-mail outbox entry. state is HELD, QUEUED or SENT. */
public record OutboxRow(
        UUID attemptId,
        UUID participantId,
        String state,
        String recipient,
        String subject,
        String body,
        UUID eventId) {}
