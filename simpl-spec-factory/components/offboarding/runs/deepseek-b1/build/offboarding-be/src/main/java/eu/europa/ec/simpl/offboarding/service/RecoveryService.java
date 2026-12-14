package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantStatusRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.AttemptLogService;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.TraceContext;
import eu.europa.ec.simpl.offboarding.store.AttemptEndRow;
import eu.europa.ec.simpl.offboarding.store.AttemptStartRow;
import eu.europa.ec.simpl.offboarding.store.OffboardingStore;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Closes attempts whose start entry has no end entry after their lock expired (AD-24, OFFB-9 AC11,
 * OFFB-11 AC18). It reads the participant status back and records the attempt as recovered, or voids
 * the start entry when the participant is still ACTIVE (nothing changed).
 */
@Service
public class RecoveryService {

    private static final Logger log = LoggerFactory.getLogger(RecoveryService.class);
    private static final int PAGE = 100;

    private final OffboardingStore store;
    private final IdentityProviderClient idp;
    private final DomainClock clock;
    private final OffboardingProperties props;
    private final EmailRenderer email;
    private final Metrics metrics;
    private final AttemptLogService attemptLog;

    public RecoveryService(
            OffboardingStore store,
            IdentityProviderClient idp,
            DomainClock clock,
            OffboardingProperties props,
            EmailRenderer email,
            Metrics metrics,
            AttemptLogService attemptLog) {
        this.store = store;
        this.idp = idp;
        this.clock = clock;
        this.props = props;
        this.email = email;
        this.metrics = metrics;
        this.attemptLog = attemptLog;
    }

    @Scheduled(fixedDelayString = "${offboarding.recovery-job-interval}")
    @SchedulerLock(name = "offboarding-recovery", lockAtMostFor = "PT120S", lockAtLeastFor = "PT0S")
    public void recover() {
        try (var ignored = TraceContext.startJob()) {
            metrics.jobRun("recovery");
            int offset = 0;
            while (true) {
                List<AttemptStartRow> open;
                try {
                    open = store.findOpenStarts(offset, PAGE);
                } catch (DataAccessException e) {
                    metrics.jobFailure("recovery");
                    log.warn("Recovery could not read open attempts", e);
                    return;
                }
                if (open.isEmpty()) {
                    return;
                }
                for (AttemptStartRow start : open) {
                    recover(start);
                }
                if (open.size() < PAGE) {
                    return;
                }
                offset += open.size();
            }
        }
    }

    private void recover(AttemptStartRow start) {
        try {
            if (store.isLockHeld(start.participantId(), clock.now())) {
                return; // the attempt may still be running within its lock TTL
            }
        } catch (DataAccessException e) {
            metrics.jobFailure("recovery");
            return;
        }
        ParticipantStatus status;
        try {
            status = idp.getParticipantStatus(start.participantId())
                    .map(ParticipantStatusRecord::status)
                    .orElse(ParticipantStatus.ACTIVE);
        } catch (NeighbourCallException e) {
            metrics.jobFailure("recovery");
            return; // try again on the next run
        }

        Instant finishedAt = clock.now();
        if (status == ParticipantStatus.ACTIVE) {
            store.voidStart(new AttemptEndRow(
                    start.attemptId(),
                    start.participantId(),
                    OffboardingResult.STOPPED,
                    ParticipantStatus.ACTIVE,
                    finishedAt,
                    0,
                    0,
                    0,
                    List.of(),
                    0,
                    false,
                    null,
                    true));
            metrics.jobItem("recovery");
            return;
        }

        OffboardingResult result;
        ParticipantStatus endStatus;
        boolean release;
        if (status == ParticipantStatus.OFFBOARDED) {
            result = start.forcedRequest() == null ? OffboardingResult.COMPLETED : OffboardingResult.FORCED;
            endStatus = ParticipantStatus.OFFBOARDED;
            release = true;
        } else {
            result = OffboardingResult.INTERRUPTED;
            endStatus = ParticipantStatus.OFFBOARDING;
            release = false;
        }

        String subject = null;
        String body = null;
        if (release) {
            Optional<ParticipantRecord> participant = idp.getParticipant(start.participantId());
            String organization =
                    participant.map(ParticipantRecord::organization).orElse("");
            subject = email.subject(organization, props.getDataSpaceName());
            body = email.body(
                    organization,
                    start.participantId().toString(),
                    start.attemptId().toString(),
                    finishedAt,
                    props.getTimeZone(),
                    props.getDataSpaceName(),
                    props.getAuthorityName(),
                    props.getAuthorityContact());
        }

        try {
            store.writeEndAndRelease(
                    new AttemptEndRow(
                            start.attemptId(),
                            start.participantId(),
                            result,
                            endStatus,
                            finishedAt,
                            0,
                            0,
                            0,
                            List.of(),
                            0,
                            true,
                            null,
                            false),
                    start.attemptId(),
                    subject,
                    body,
                    release);
            metrics.jobItem("recovery");
            logRecovered(start, result, endStatus, finishedAt, release);
        } catch (DataAccessException e) {
            metrics.jobFailure("recovery");
            log.warn("Recovery could not close attempt {}", start.attemptId(), e);
        }
    }

    /**
     * Logs the attempt the job closes as a full attempt record with recovered true (REG-002,
     * OFFB-9 AC11, OFFB-11 AC15), not a plain line.
     */
    private void logRecovered(
            AttemptStartRow start,
            OffboardingResult result,
            ParticipantStatus endStatus,
            Instant finishedAt,
            boolean release) {
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("id", start.attemptId().toString());
        Map<String, Object> participant = new LinkedHashMap<>();
        participant.put("id", start.participantId().toString());
        participant.put("status", endStatus.name());
        record.put("participant", participant);
        record.put("requestedBy", start.requestedBy());
        record.put("requestedAt", start.requestedAt().toString());
        record.put("finishedAt", finishedAt.toString());
        record.put("reason", start.reason());
        record.put("result", result.name());
        record.put(
                "checks",
                start.checks().stream()
                        .map(c -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("check", c.check().name());
                            m.put("outcome", c.outcome().name());
                            if (c.outcome() == CheckOutcome.FAILED) {
                                m.put("activeCount", c.activeCount());
                            }
                            return m;
                        })
                        .toList());
        record.put("revokedCredentials", 0);
        record.put("failedRevocations", 0);
        record.put("disabledAccounts", 0);
        record.put("disabledUserIds", List.of());
        record.put("failedAccounts", 0);
        NotificationState notification =
                (result == OffboardingResult.STOPPED || result == OffboardingResult.INTERRUPTED)
                        ? NotificationState.NOT_APPLICABLE
                        : (release ? NotificationState.QUEUED : NotificationState.NO_ADDRESS);
        record.put("notification", notification.name());
        record.put("recovered", true);
        if (start.forcedRequest() != null) {
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("id", start.forcedRequest().id().toString());
            f.put("requestedBy", start.forcedRequest().requestedBy());
            f.put("confirmedBy", start.forcedRequest().confirmedBy());
            f.put("reason", start.forcedRequest().reason());
            record.put("forcedRequest", f);
        }
        attemptLog.logAttempt(record);
    }
}
