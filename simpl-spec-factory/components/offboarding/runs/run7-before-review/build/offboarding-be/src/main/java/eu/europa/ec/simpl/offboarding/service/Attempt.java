package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord.ForcedRequestSummary;
import eu.europa.ec.simpl.offboarding.domain.ParticipantInfo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An off-boarding attempt while it runs. */
public record Attempt(
        UUID id,
        ParticipantInfo participant,
        String requestedBy,
        Instant requestedAt,
        String reason,
        List<CheckOutcome> checks,
        ForcedRequestSummary forced,
        String correlationId) {}
