package eu.europa.ec.simpl.offboarding.store;

import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** The append-only end entry of an attempt (AD-24). voided marks a start entry closed as void. */
public record AttemptEndRow(
        UUID attemptId,
        UUID participantId,
        OffboardingResult result,
        ParticipantStatus participantStatus,
        Instant finishedAt,
        int revokedCredentials,
        int failedRevocations,
        int disabledAccounts,
        List<UUID> disabledUserIds,
        int failedAccounts,
        boolean recovered,
        String interruptionReason,
        boolean voided) {}
