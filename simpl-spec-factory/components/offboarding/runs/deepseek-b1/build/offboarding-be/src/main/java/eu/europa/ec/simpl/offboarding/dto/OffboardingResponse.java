package eu.europa.ec.simpl.offboarding.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One recorded off-boarding attempt (OB-R13). recovered, forcedRequest and interruptionReason are
 * present only in the states the contract names.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OffboardingResponse(
        UUID id,
        ParticipantStateResponse participant,
        String requestedBy,
        Instant requestedAt,
        Instant finishedAt,
        String reason,
        OffboardingResult result,
        List<CheckOutcomeResponse> checks,
        int revokedCredentials,
        int failedRevocations,
        int disabledAccounts,
        List<UUID> disabledUserIds,
        int failedAccounts,
        NotificationState notification,
        Boolean recovered,
        ForcedRequestSummaryResponse forcedRequest,
        String interruptionReason) {}
