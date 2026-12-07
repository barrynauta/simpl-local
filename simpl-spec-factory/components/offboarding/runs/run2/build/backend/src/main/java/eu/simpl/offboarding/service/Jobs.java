package eu.simpl.offboarding.service;

import eu.simpl.offboarding.client.Neighbours;
import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.domain.Types.NotificationState;
import eu.simpl.offboarding.domain.Types.Participant;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import eu.simpl.offboarding.domain.Types.Result;
import eu.simpl.offboarding.store.OffboardingStore;
import eu.simpl.offboarding.store.Records.EndEntry;
import eu.simpl.offboarding.store.Records.OpenAttempt;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The expiry job (D112) and the recovery job (AD-24), each run by one instance at a time (E110). */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    private static final long EXPIRY_KEY = 7_301_002L;
    private static final long RECOVERY_KEY = 7_301_003L;

    private final OffboardingStore store;
    private final Neighbours neighbours;
    private final OffboardingService service;
    private final AttemptLog attemptLog;
    private final OutboxRelay relay;
    private final MeterRegistry meters;

    public Jobs(OffboardingStore store, Neighbours neighbours, OffboardingService service, AttemptLog attemptLog,
                OutboxRelay relay, MeterRegistry meters) {
        this.store = store;
        this.neighbours = neighbours;
        this.service = service;
        this.attemptLog = attemptLog;
        this.relay = relay;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.expiry-interval}", initialDelayString = "PT5S")
    public void expire() {
        count("expiry", "runs", 1);
        try {
            store.runExclusive(EXPIRY_KEY, () -> count("expiry", "items", store.expireDue()));
        } catch (RuntimeException e) {
            count("expiry", "failures", 1);
        }
    }

    @Scheduled(fixedDelayString = "${offboarding.jobs.recovery-interval}", initialDelayString = "PT5S")
    public void recover() {
        count("recovery", "runs", 1);
        try {
            store.runExclusive(RECOVERY_KEY, () -> {
                List<OpenAttempt> open = store.openAttemptsWithoutLock(20);
                for (OpenAttempt attempt : open) {
                    recoverOne(attempt);
                }
            });
        } catch (RuntimeException e) {
            count("recovery", "failures", 1);
        }
    }

    /** Closes one open attempt from the participant's status read back (AD-24, V2, A38). */
    void recoverOne(OpenAttempt open) {
        Neighbours.ParticipantRead read = neighbours.readParticipant(open.participantId());
        if (!(read instanceof Neighbours.Found(Participant p))) {
            return;
        }
        if (p.status() == ParticipantStatus.ACTIVE) {
            store.closeVoid(open.id(), open.participantId(), OffboardingService.now());
            count("recovery", "items", 1);
            return;
        }
        boolean offboarded = p.status() == ParticipantStatus.OFFBOARDED;
        Result result = offboarded ? (open.forced() ? Result.FORCED : Result.COMPLETED) : Result.INTERRUPTED;
        EndEntry end = new EndEntry(open.id(), open.participantId(), OffboardingService.now(), result, p.status(), 0, 0,
                List.of(), 0, true, null);
        EmailRenderer.Email email = EmailRenderer.render(service.emailSettings(), p.organization(), p.id(), open.id(),
                end.finishedAt());
        try {
            store.insertEnd(end, email.subject(), email.body());
        } catch (DuplicateKeyException e) {
            end = new EndEntry(open.id(), open.participantId(), end.finishedAt(), Result.INTERRUPTED, p.status(), 0, 0,
                    List.of(), 0, true, OffboardingService.ANOTHER_ATTEMPT_COMPLETED);
            store.insertEnd(end, null, null);
        }
        count("recovery", "items", 1);
        store.findAttempt(open.participantId(), open.id()).ifPresent(attemptLog::recorded);
        NotificationState state = store.notificationOf(open.id(), end.result());
        if (state == NotificationState.QUEUED) {
            relay.trigger();
        }
        LOG.info("recovered attempt {} as {}", open.id(), end.result());
    }

    private void count(String job, String what, int n) {
        Counter.builder("offboarding.job." + what).tag("job", job).register(meters).increment(n);
    }
}
