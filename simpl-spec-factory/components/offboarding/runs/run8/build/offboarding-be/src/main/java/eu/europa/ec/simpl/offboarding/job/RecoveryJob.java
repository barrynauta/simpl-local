package eu.europa.ec.simpl.offboarding.job;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.config.DomainClock;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.Deadline;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.InterruptionReason;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.service.AttemptLogger;
import eu.europa.ec.simpl.offboarding.service.OffboardingMetrics;
import eu.europa.ec.simpl.offboarding.store.AttemptStore;
import eu.europa.ec.simpl.offboarding.store.OutboxStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.extern.log4j.Log4j2;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;

/**
 * Closes attempts with a start entry and no end entry whose lock expired (AD-24, A38). Pages through every open
 * attempt with a keyset, so one failing item never hides the rest (REG-005). Reads the participant status:
 * OFFBOARDED gives COMPLETED or FORCED, OFFBOARDING gives INTERRUPTED, ACTIVE closes it void. Every closed attempt
 * gets recovered true, counts 0, and its record in the log (REG-002).
 */
@Log4j2
@Component
public class RecoveryJob {

    private static final Duration MARGIN = Duration.ofSeconds(5);

    private final AttemptStore attempts;
    private final OutboxStore outbox;
    private final IdentityProviderClient identityProvider;
    private final EmailRenderer renderer;
    private final AttemptLogger attemptLogger;
    private final OffboardingMetrics metrics;
    private final DomainClock domainClock;
    private final Clock systemClock;
    private final OffboardingProperties properties;

    public RecoveryJob(
            AttemptStore attempts,
            OutboxStore outbox,
            IdentityProviderClient identityProvider,
            EmailRenderer renderer,
            AttemptLogger attemptLogger,
            OffboardingMetrics metrics,
            DomainClock domainClock,
            Clock systemClock,
            OffboardingProperties properties) {
        this.attempts = attempts;
        this.outbox = outbox;
        this.identityProvider = identityProvider;
        this.renderer = renderer;
        this.attemptLogger = attemptLogger;
        this.metrics = metrics;
        this.domainClock = domainClock;
        this.systemClock = systemClock;
        this.properties = properties;
    }

    /** One run over every open attempt; returns the number closed. Item failures are counted, not thrown. */
    public int run() {
        Instant startedBefore =
                domainClock.instant().minus(properties.lockTtl()).minus(MARGIN);
        int closed = 0;
        int failures = 0;
        UUID after = null;
        while (true) {
            List<AttemptStore.Open> page = attempts.openAfter(after, properties.recoveryPageSize(), startedBefore);
            for (AttemptStore.Open open : page) {
                after = open.start().id();
                if (!open.lockExpired()) {
                    continue;
                }
                try {
                    if (close(open.start())) {
                        closed++;
                    }
                } catch (RuntimeException e) {
                    failures++;
                    log.warn("Recovery of attempt {} failed: {}", open.start().id(), e.toString());
                }
            }
            if (page.size() < properties.recoveryPageSize()) {
                break;
            }
        }
        if (failures > 0) {
            metrics.jobFailure("recovery");
        }
        return closed;
    }

    boolean close(AttemptStore.Start start) {
        Deadline deadline = Deadline.in(systemClock, properties.callDeadline());
        ParticipantStatus status = identityProvider.status(start.participantId(), deadline);
        Instant now = domainClock.instant();
        if (status == ParticipantStatus.ACTIVE) {
            attempts.writeVoid(start.id(), start.participantId(), now);
            log.info("Attempt {} closed void: the participant is still ACTIVE", start.id());
            return true;
        }
        boolean offboarded = status == ParticipantStatus.OFFBOARDED;
        OffboardingResult result = !offboarded
                ? OffboardingResult.INTERRUPTED
                : start.forced() == null ? OffboardingResult.COMPLETED : OffboardingResult.FORCED;
        OutboxStore.Release release = OutboxStore.Release.drop(start.id());
        if (offboarded && outbox.heldFor(start.id())) {
            EmailRenderer.Rendered mail =
                    renderer.render(outbox.organizationOf(start.id()), start.participantId(), start.id(), now);
            release = new OutboxStore.Release(start.id(), true, mail.subject(), mail.message());
        }
        try {
            attempts.writeEnd(end(start, result, status, now, null), release);
        } catch (DuplicateKeyException e) {
            if (attempts.hasEnd(start.id())) {
                return false;
            }
            attempts.writeEnd(
                    end(
                            start,
                            OffboardingResult.INTERRUPTED,
                            status,
                            now,
                            InterruptionReason.ANOTHER_ATTEMPT_COMPLETED),
                    OutboxStore.Release.drop(start.id()));
        }
        AttemptRecord record = attempts.find(start.participantId(), start.id()).orElseThrow();
        metrics.attempt(record.result());
        attemptLogger.recorded(record);
        return true;
    }

    private static AttemptStore.End end(
            AttemptStore.Start start,
            OffboardingResult result,
            ParticipantStatus status,
            Instant now,
            InterruptionReason reason) {
        return new AttemptStore.End(
                start.id(), start.participantId(), result, status, now, 0, 0, List.of(), 0, true, reason);
    }
}
