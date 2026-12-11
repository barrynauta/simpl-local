package eu.europa.ec.simpl.offboarding.service;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.offboarding.domain.Model.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.Model.ForcedSummary;
import eu.europa.ec.simpl.offboarding.store.Store;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** The Offboarding schema of offboarding-v1.yaml; the same body for the 201 and for getOffboarding (D156). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OffboardingView(
        String id,
        ParticipantState participant,
        String requestedBy,
        String requestedAt,
        String finishedAt,
        String reason,
        String result,
        List<CheckOutcome> checks,
        int revokedCredentials,
        int failedRevocations,
        int disabledAccounts,
        List<String> disabledUserIds,
        int failedAccounts,
        String notification,
        Boolean recovered,
        ForcedSummary forcedRequest,
        String interruptionReason) {

    public record ParticipantState(String id, String status) {}

    public static String time(Instant i) {
        return i == null ? null : DateTimeFormatter.ISO_INSTANT.format(i);
    }

    public static OffboardingView of(Store.Attempt a) {
        Store.Start s = a.start();
        Store.End e = a.end();
        boolean completed = "COMPLETED".equals(e.result()) || "FORCED".equals(e.result());
        String notification;
        if (!completed) {
            notification = "NOT_APPLICABLE";
        } else if (a.outboxState() == null) {
            notification = "NO_ADDRESS";
        } else if ("SENT".equals(a.outboxState())) {
            notification = "SENT";
        } else {
            notification = "QUEUED";
        }
        ForcedSummary forced = s.forcedRequestId() == null
                ? null
                : new ForcedSummary(
                        s.forcedRequestId().toString(), s.forcedRequestedBy(), s.forcedConfirmedBy(), s.reason());
        return new OffboardingView(
                s.id().toString(),
                new ParticipantState(s.participantId(), e.participantStatus()),
                s.requestedBy(),
                time(s.requestedAt()),
                time(e.finishedAt()),
                s.reason(),
                e.result(),
                s.checks(),
                e.counts().revokedCredentials(),
                e.counts().failedRevocations(),
                e.counts().disabledAccounts(),
                e.counts().disabledUserIds(),
                e.counts().failedAccounts(),
                notification,
                e.recovered() ? Boolean.TRUE : null,
                forced,
                e.interruptionReason());
    }
}
