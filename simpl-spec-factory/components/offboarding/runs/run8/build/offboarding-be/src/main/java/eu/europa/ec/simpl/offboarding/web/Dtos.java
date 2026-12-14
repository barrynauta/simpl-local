package eu.europa.ec.simpl.offboarding.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Answer bodies of the published API (offboarding-v1.yaml); absent members are left out. */
public final class Dtos {

    private Dtos() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ParticipantState(String id, String status) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Check(String check, String outcome, Integer activeCount) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ForcedRequestSummary(String id, String requestedBy, String confirmedBy, String reason) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Offboarding(
            String id,
            ParticipantState participant,
            String requestedBy,
            String requestedAt,
            String finishedAt,
            String result,
            String reason,
            List<Check> checks,
            int revokedCredentials,
            int failedRevocations,
            int disabledAccounts,
            List<String> disabledUserIds,
            int failedAccounts,
            String notification,
            Boolean recovered,
            ForcedRequestSummary forcedRequest,
            String interruptionReason) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ForcedOffboardingRequest(
            String id,
            String participantId,
            String state,
            String reason,
            String basedOnOffboardingId,
            String requestedBy,
            String requestedAt,
            String expiresAt,
            String confirmedBy,
            String offboardingId,
            String cancelledBy) {}

    public record ForcedOffboardingRequestList(List<ForcedOffboardingRequest> items) {}
}
