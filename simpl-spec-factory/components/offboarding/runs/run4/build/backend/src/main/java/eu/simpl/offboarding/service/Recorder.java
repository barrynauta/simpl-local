package eu.simpl.offboarding.service;

import eu.simpl.offboarding.config.DomainClock;
import eu.simpl.offboarding.domain.CheckOutcome;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.observability.CallContext;
import eu.simpl.offboarding.store.AttemptRecord;
import eu.simpl.offboarding.store.AttemptStore;
import eu.simpl.offboarding.store.ForcedRequestStore;
import eu.simpl.offboarding.store.SupportStores;
import eu.simpl.offboarding.web.ApiException;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Writes the attempt entries (AD-24, M5): STOPPED in one go; a start entry with a held outbox entry before the
 * mark; the end entry and the release of the e-mail in one transaction. At most one COMPLETED or FORCED end
 * entry per participant (A39). Every ended attempt is logged with its full record as a nested object (A26).
 */
@Component
public class Recorder {

    public static final String ANOTHER_ATTEMPT_COMPLETED = "ANOTHER_ATTEMPT_COMPLETED";
    private static final Logger LOG = LoggerFactory.getLogger("offboarding.attempts");

    private final AttemptStore attempts;
    private final SupportStores support;
    private final ForcedRequestStore forced;
    private final TransactionTemplate tx;
    private final EmailRenderer email;
    private final DomainClock clock;
    private final MeterRegistry meters;

    public Recorder(AttemptStore attempts, SupportStores support, ForcedRequestStore forced, TransactionTemplate tx,
                    EmailRenderer email, DomainClock clock, MeterRegistry meters) {
        this.attempts = attempts;
        this.support = support;
        this.forced = forced;
        this.tx = tx;
        this.email = email;
        this.clock = clock;
        this.meters = meters;
    }

    public Instant now() {
        return clock.now().truncatedTo(ChronoUnit.MILLIS);
    }

    /** A STOPPED attempt, written in one go; a confirmed forced request becomes CONFIRMED with it. */
    public AttemptRecord stopped(Plan plan, List<CheckOutcome> checks) {
        Instant finished = later(plan.requestedAt());
        tx.executeWithoutResult(s -> {
            attempts.insertStart(start(plan, checks, false));
            attempts.insertEnd(new AttemptStore.End(plan.id(), plan.participantId(), Result.STOPPED, plan.participant().status(),
                    finished, 0, 0, List.of(), 0, false, null));
            confirmForced(plan);
        });
        AttemptRecord record = new AttemptRecord(plan.id(), plan.participantId(), plan.participant().status(),
                plan.operator().userId(), plan.requestedAt(), finished, plan.reason(), Result.STOPPED, checks, 0, 0,
                List.of(), 0, NotificationState.NOT_APPLICABLE, false, plan.forced(), null);
        log(record, null);
        return record;
    }

    /** The start entry and the held outbox entry, before any change (503 when it cannot be written). */
    public void start(Plan plan, List<CheckOutcome> checks) {
        tx.executeWithoutResult(s -> {
            attempts.insertStart(start(plan, checks, true));
            support.insertHeld(plan.id(), plan.participantId(), plan.participant().organization(),
                    blankToNull(plan.participant().applicantEmail()), plan.correlationId(), CallContext.outgoingTraceparent());
            confirmForced(plan);
        });
    }

    private void confirmForced(Plan plan) {
        if (plan.forced() != null && !forced.confirm(plan.forced().id(), plan.forced().confirmedBy(), plan.id())) {
            throw ApiException.invalidState("The request is not pending");
        }
    }

    /** Closes the start entry as void when nothing changed. */
    public void closeVoid(UUID offboardingId, UUID participantId) {
        tx.executeWithoutResult(s -> {
            attempts.insertVoid(offboardingId, participantId, now());
            support.drop(offboardingId);
        });
    }

    /** The end entry of an attempt that passed the mark. */
    public AttemptRecord end(Plan plan, List<CheckOutcome> checks, ChangeSteps.Progress progress) {
        boolean completed = progress.offboarded();
        Result result = completed ? (plan.forced() != null ? Result.FORCED : Result.COMPLETED) : Result.INTERRUPTED;
        AttemptStore.End end = new AttemptStore.End(plan.id(), plan.participantId(), result,
                completed ? ParticipantStatus.OFFBOARDED : ParticipantStatus.OFFBOARDING, later(plan.requestedAt()),
                progress.revoked(), progress.failedRevocations(), progress.disabledUserIds(), progress.failedAccounts(), false, null);
        AttemptStore.End written = writeEnd(end, plan.participant().organization());
        AttemptRecord record = new AttemptRecord(plan.id(), plan.participantId(), written.participantStatus(),
                plan.operator().userId(), plan.requestedAt(), written.finishedAt(), plan.reason(), written.result(), checks,
                written.revoked(), written.failedRevocations(), written.disabledUserIds(), written.failedAccounts(),
                AttemptStoreNotification.of(written.result(), support, plan.id(), plan.participant().applicantEmail()),
                false, plan.forced(), written.interruptionReason());
        log(record, null);
        return record;
    }

    /** Writes the end entry; when another attempt already completed, records INTERRUPTED instead (A39). */
    public AttemptStore.End writeEnd(AttemptStore.End end, String organization) {
        boolean completes = end.result() == Result.COMPLETED || end.result() == Result.FORCED;
        try {
            tx.executeWithoutResult(s -> {
                attempts.insertEnd(end);
                if (completes) {
                    releaseEmail(end, organization);
                } else {
                    support.drop(end.offboardingId());
                }
            });
            return end;
        } catch (DuplicateKeyException e) {
            AttemptStore.End second = new AttemptStore.End(end.offboardingId(), end.participantId(), Result.INTERRUPTED,
                    ParticipantStatus.OFFBOARDED, end.finishedAt(), end.revoked(), end.failedRevocations(), end.disabledUserIds(),
                    end.failedAccounts(), end.recovered(), ANOTHER_ATTEMPT_COMPLETED);
            tx.executeWithoutResult(s -> {
                attempts.insertEnd(second);
                support.drop(end.offboardingId());
            });
            return second;
        }
    }

    private void releaseEmail(AttemptStore.End end, String organization) {
        var held = support.held(end.offboardingId());
        if (held.isEmpty() || held.get().recipient() == null) {
            support.release(end.offboardingId(), null, null);
            return;
        }
        String org = held.get().organization() != null ? held.get().organization() : organization;
        EmailRenderer.Email mail = email.render(org, end.participantId(), end.offboardingId(), end.finishedAt());
        support.release(end.offboardingId(), mail.subject(), mail.body());
    }

    private AttemptStore.Start start(Plan plan, List<CheckOutcome> checks, boolean passed) {
        return new AttemptStore.Start(plan.id(), plan.participantId(), plan.operator().userId(), plan.requestedAt(),
                plan.reason(), checks, passed, plan.forced(), plan.correlationId());
    }

    private Instant later(Instant requestedAt) {
        Instant now = now();
        return now.isBefore(requestedAt) ? requestedAt : now;
    }

    /** One structured log line with the record as a nested object under 'offboarding' (A26, Q108). */
    public void log(AttemptRecord record, String note) {
        Map<String, Object> fields = new LinkedHashMap<>(record.toJson());
        if (ANOTHER_ATTEMPT_COMPLETED.equals(record.interruptionReason())) {
            fields.put("interruptionText", "another attempt completed first");
        }
        meters.counter("offboarding_attempts", "result", record.result().name()).increment();
        LOG.info("Off-boarding attempt {} ended {}{}", record.id(), record.result(), note == null ? "" : " (" + note + ")",
                StructuredArguments.keyValue("offboarding", fields));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    /** The notification state of a just-written end entry (C30: the state when the answer is built). */
    static final class AttemptStoreNotification {
        private AttemptStoreNotification() {
        }

        static NotificationState of(Result result, SupportStores support, UUID id, String applicantEmail) {
            if (result != Result.COMPLETED && result != Result.FORCED) {
                return NotificationState.NOT_APPLICABLE;
            }
            return blankToNull(applicantEmail) == null ? NotificationState.NO_ADDRESS : NotificationState.QUEUED;
        }
    }
}
