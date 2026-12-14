package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestSummary;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The append-only start entry of an attempt (AD-24). */
public record AttemptStartRow(
        UUID attemptId,
        UUID participantId,
        String requestedBy,
        Instant requestedAt,
        String reason,
        List<CheckResult> checks,
        ForcedRequestSummary forcedRequest) {}
