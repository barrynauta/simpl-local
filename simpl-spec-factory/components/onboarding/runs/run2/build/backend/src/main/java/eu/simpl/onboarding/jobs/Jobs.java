package eu.simpl.onboarding.jobs;

import eu.simpl.onboarding.client.KeycloakAdminClient;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.Enums.ExecutionStatus;
import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.persistence.AccountDeletionEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.service.BusinessLog;
import eu.simpl.onboarding.service.MailOutbox;
import eu.simpl.onboarding.service.Transitions;
import eu.simpl.onboarding.api.Dtos.RemarkDto;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

/**
 * The background jobs of D12, D13 and D7 (stuck evaluations). Each run holds a database lock (E7, Q5) so one replica
 * runs it, and each item is its own transaction so no run leaves a half-done change (Q7).
 */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    static final String INACTIVITY = "Closed due to inactivity";
    private static final Set<String> OPEN = Set.of(RequestStatus.IN_PROGRESS.name(), RequestStatus.EVALUATING.name(),
            RequestStatus.IN_REVIEW.name());

    private final Repositories.Requests requests;
    private final Repositories.Executions executions;
    private final Repositories.AccountDeletions accountDeletions;
    private final KeycloakAdminClient keycloak;
    private final Transitions transitions;
    private final MailOutbox mail;
    private final BusinessLog log;
    private final OnboardingProperties props;
    private final TransactionTemplate tx;
    private final MeterRegistry meters;

    public Jobs(Repositories.Requests requests, Repositories.Executions executions,
                Repositories.AccountDeletions accountDeletions, KeycloakAdminClient keycloak, Transitions transitions,
                MailOutbox mail, BusinessLog log, OnboardingProperties props, TransactionTemplate tx,
                MeterRegistry meters) {
        this.requests = requests;
        this.executions = executions;
        this.accountDeletions = accountDeletions;
        this.keycloak = keycloak;
        this.transitions = transitions;
        this.mail = mail;
        this.log = log;
        this.props = props;
        this.tx = tx;
        this.meters = meters;
    }

    /** D12: IN_PROGRESS past lastStatusUpdateTimestamp + timeframe moves to REJECTED. */
    @Scheduled(fixedDelayString = "${onboarding.expiry-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "expiry", lockAtMostFor = "PT10M")
    public void expiry() {
        runJob("expiry", () -> {
            int n = 0;
            for (UUID id : requests.findExpired(props.expiryHourLength().toMillis())) {
                n += item("expiry", () -> tx.execute(s -> requests.findById(id)
                        .filter(r -> RequestStatus.IN_PROGRESS.name().equals(r.getStatus()))
                        .map(r -> {
                            r.setRejectionCause(INACTIVITY);
                            transitions.move(r, RequestStatus.REJECTED, null);
                            requests.saveAndFlush(r);
                            mail.toApplicant(r, MailOutbox.ApplicantEvent.REJECTED);
                            return 1;
                        }).orElse(0)));
            }
            return n;
        });
    }

    /** D7: EVALUATING older than the evaluation timeout moves to IN_REVIEW; unfinished executions become FAULT. */
    @Scheduled(fixedDelayString = "${onboarding.stuck-job-interval}", initialDelayString = "PT7S")
    @SchedulerLock(name = "stuck", lockAtMostFor = "PT10M")
    public void stuck() {
        runJob("stuck", () -> {
            int n = 0;
            Instant before = Instant.now().minus(props.evaluationTimeout());
            for (UUID id : requests.findStuck(before)) {
                n += item("stuck", () -> tx.execute(s -> requests.findById(id)
                        .filter(r -> RequestStatus.EVALUATING.name().equals(r.getStatus()))
                        .map(r -> {
                            String remark = JsonMapper.builder().build().writeValueAsString(List.of(new RemarkDto(
                                    "EVALUATION_TIMEOUT", "The evaluation did not end within the timeout", null)));
                            executions.findByRequestIdOrderByPositionAsc(id).stream()
                                    .filter(e -> ExecutionStatus.IN_PROGRESS.name().equals(e.getStatus())
                                            || e.getRunToken() != null)
                                    .forEach(e -> {
                                        e.setStatus(ExecutionStatus.FAULT.name());
                                        e.setRunToken(null);
                                        e.setRemarks(remark);
                                        e.setExecutionEnd(Instant.now());
                                        executions.save(e);
                                    });
                            transitions.move(r, RequestStatus.IN_REVIEW, null);
                            requests.saveAndFlush(r);
                            mail.readyForReview(r);
                            return 1;
                        }).orElse(0)));
            }
            return n;
        });
    }

    /** D13: REJECTED requests older than the retention period are deleted, the account first when it is the last. */
    @Scheduled(fixedDelayString = "${onboarding.retention-job-interval}", initialDelayString = "PT9S")
    @SchedulerLock(name = "retention", lockAtMostFor = "PT30M")
    public void retention() {
        runJob("retention", () -> {
            int n = 0;
            Instant before = Instant.now().minus(props.retentionPeriod());
            for (UUID id : requests.findRetentionCandidates(before)) {
                n += item("retention", () -> retainOne(id));
            }
            return n;
        });
    }

    private int retainOne(UUID id) {
        RequestEntity r = tx.execute(s -> requests.findById(id).orElse(null));
        if (r == null || !RequestStatus.REJECTED.name().equals(r.getStatus())) {
            return 0;
        }
        boolean last = tx.execute(s -> requests.countByOwnerSub(r.getOwnerSub())) == 1;
        if (last) {
            keycloak.deleteUser(r.getOwnerSub());
            log.event(BusinessLog.ACCOUNT_DELETED, null).request(id).put("deletedUserId", r.getOwnerSub()).log();
        }
        tx.executeWithoutResult(s -> requests.deleteNow(id));
        log.event(BusinessLog.DELETED, null).request(id).put("fromStatus", r.getStatus()).log();
        return 1;
    }

    /** D13: DELETE /user marks; this job deletes the open requests, then the Keycloak account. */
    @Scheduled(fixedDelayString = "${onboarding.account-deletion-job-interval}", initialDelayString = "PT6S")
    @SchedulerLock(name = "account-deletion", lockAtMostFor = "PT10M")
    public void accountDeletion() {
        runJob("account-deletion", () -> {
            int n = 0;
            for (AccountDeletionEntity mark : tx.execute(s -> accountDeletions.findAll())) {
                n += item("account-deletion", () -> deleteAccount(mark.getUserSub()));
            }
            return n;
        });
    }

    private int deleteAccount(String sub) {
        List<RequestEntity> open = tx.execute(s -> requests.findByOwnerSubAndStatusIn(sub, OPEN));
        UUID trigger = null;
        for (RequestEntity r : open) {
            tx.executeWithoutResult(s -> requests.deleteNow(r.getId()));
            log.event(BusinessLog.DELETED, null).request(r.getId()).put("fromStatus", r.getStatus()).log();
            trigger = r.getId();
        }
        keycloak.deleteUser(sub);
        log.event(BusinessLog.ACCOUNT_DELETED, null).request(trigger).put("deletedUserId", sub).log();
        tx.executeWithoutResult(s -> accountDeletions.deleteById(sub));
        return 1;
    }

    private void runJob(String job, Supplier<Integer> body) {
        try {
            int items = body.get();
            meters.counter("onboarding.job.runs", "job", job, "outcome", "success").increment();
            meters.counter("onboarding.job.items", "job", job).increment(items);
        } catch (RuntimeException e) {
            meters.counter("onboarding.job.runs", "job", job, "outcome", "failure").increment();
            LOG.warn("job {} failed: {}", job, e.toString());
        }
    }

    private int item(String job, Supplier<Integer> body) {
        try {
            Integer n = body.get();
            return n == null ? 0 : n;
        } catch (OptimisticLockingFailureException e) {
            return 0;
        } catch (RuntimeException e) {
            meters.counter("onboarding.job.failures", "job", job).increment();
            LOG.warn("job {} item failed: {}", job, e.toString());
            return 0;
        }
    }
}
