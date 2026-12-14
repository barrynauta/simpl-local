package eu.europa.ec.simpl.onboarding.jobs;

import eu.europa.ec.simpl.onboarding.client.KeycloakAdminClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestRepository;
import eu.europa.ec.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.europa.ec.simpl.onboarding.persistence.RuleSnapshotEntity;
import eu.europa.ec.simpl.onboarding.service.AccountService;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import eu.europa.ec.simpl.onboarding.service.Transitions;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

/**
 * The system jobs (D7, D12 as settled, D13, SIMPL-12206), each under a ShedLock database lock (E7). Every job catches
 * its own failures so a store outage only logs.
 */
@Component
@ConditionalOnProperty(name = "onboarding.jobs-enabled", havingValue = "true", matchIfMissing = true)
public class Jobs {

    public static final String EXPIRY_CAUSE = "Closed due to inactivity";

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);

    private final OnboardingRequestRepository requests;
    private final RequestService requestService;
    private final AccountService accounts;
    private final KeycloakAdminClient keycloak;
    private final Transitions transitions;
    private final OnboardingProperties properties;
    private final ObjectMapper mapper;
    private final TransactionTemplate tx;
    private final Clock clock;

    public Jobs(
            OnboardingRequestRepository requests,
            RequestService requestService,
            AccountService accounts,
            KeycloakAdminClient keycloak,
            Transitions transitions,
            OnboardingProperties properties,
            ObjectMapper mapper,
            PlatformTransactionManager transactionManager,
            Clock clock) {
        this.requests = requests;
        this.requestService = requestService;
        this.accounts = accounts;
        this.keycloak = keycloak;
        this.transitions = transitions;
        this.properties = properties;
        this.mapper = mapper;
        this.tx = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    /** D12: IN_PROGRESS requests whose timeframe has passed since the last status change become REJECTED. */
    @Scheduled(fixedDelayString = "${onboarding.expiry.job-interval}", initialDelayString = "PT10S")
    @SchedulerLock(name = "expiry")
    public void expire() {
        guarded("expiry", () -> {
            Instant now = clock.instant();
            for (OnboardingRequestEntity candidate : requests.findByStatus(RequestStatus.IN_PROGRESS)) {
                Instant due = candidate
                        .getLastStatusUpdateTimestamp()
                        .plus(length(candidate.getExpirationTimeframe(), candidate.getExpirationTimeframeTimeUnit()));
                if (!due.isAfter(now)) {
                    UUID id = candidate.getId();
                    tx.executeWithoutResult(status -> requests.findById(id)
                            .filter(r -> r.getStatus() == RequestStatus.IN_PROGRESS)
                            .ifPresent(r -> transitions.expire(r, EXPIRY_CAUSE)));
                }
            }
        });
    }

    /** HOUR = the configured hour length (test knob, E6), DAY = 24 of it, YEAR = 365.2425 days (D12 as settled). */
    public Duration length(long amount, TimeUnit unit) {
        Duration hour = properties.expiry().hourLength();
        return switch (unit) {
            case HOUR -> hour.multipliedBy(amount);
            case DAY -> hour.multipliedBy(24L * amount);
            case YEAR -> Duration.ofNanos(Math.round(hour.toNanos() * 24 * 365.2425 * amount));
        };
    }

    /** SIMPL-12206: an evaluation running longer than the timeout goes to IN_REVIEW; unfinished executions FAULT. */
    @Scheduled(fixedDelayString = "${onboarding.evaluation.stuck-job-interval}", initialDelayString = "PT15S")
    @SchedulerLock(name = "stuck-evaluation")
    public void releaseStuckEvaluations() {
        guarded("stuck-evaluation", () -> {
            Instant limit = clock.instant().minus(properties.evaluation().timeout());
            for (OnboardingRequestEntity candidate :
                    requests.findByStatusAndLastStatusUpdateTimestampBefore(RequestStatus.EVALUATING, limit)) {
                UUID id = candidate.getId();
                tx.executeWithoutResult(status -> requests.findById(id)
                        .filter(r -> r.getStatus() == RequestStatus.EVALUATING)
                        .ifPresent(r -> {
                            Instant now = clock.instant();
                            for (RuleSnapshotEntity s : r.getRuleSnapshots()) {
                                RuleExecutionEntity e = s.getExecution();
                                if (e != null
                                        && (e.getStatus() == ExecutionStatus.IN_PROGRESS
                                                || e.getStatus() == ExecutionStatus.NOT_EXECUTED)) {
                                    String remarks = mapper.writeValueAsString(List.of(java.util.Map.of(
                                            "code", "TIMEOUT",
                                            "message", "The evaluation did not finish in time",
                                            "ruleName", s.getName())));
                                    e.finish(ExecutionStatus.FAULT, remarks, now);
                                }
                            }
                            transitions.move(r, RequestStatus.IN_REVIEW, BusinessLog.Actor.SYSTEM);
                        }));
            }
        });
    }

    /** D13: REJECTED requests older than the retention period are deleted, with the account when it has no other. */
    @Scheduled(fixedDelayString = "${onboarding.retention.job-interval}", initialDelayString = "PT20S")
    @SchedulerLock(name = "retention")
    public void applyRetention() {
        guarded("retention", () -> {
            Instant limit = clock.instant().minus(properties.retention().period());
            for (OnboardingRequestEntity candidate :
                    requests.findByStatusAndLastStatusUpdateTimestampBefore(RequestStatus.REJECTED, limit)) {
                UUID id = candidate.getId();
                String applicantId = candidate.getApplicantId();
                try {
                    boolean onlyRequest =
                            requests.findByApplicantId(applicantId).size() == 1;
                    if (onlyRequest) {
                        keycloak.deleteApplicant(applicantId);
                    }
                    tx.executeWithoutResult(status ->
                            requests.findById(id).ifPresent(r -> requestService.remove(r, BusinessLog.Actor.SYSTEM)));
                    if (onlyRequest) {
                        LOG.info("Applicant account removed with its last onboarding request");
                    }
                } catch (RuntimeException e) {
                    LOG.warn("Retention of request {} failed, retried on the next run: {}", id, e.getMessage());
                }
            }
        });
    }

    @Scheduled(fixedDelayString = "${onboarding.account-deletion-job-interval}", initialDelayString = "PT5S")
    @SchedulerLock(name = "account-deletion")
    public void deleteAccounts() {
        guarded("account-deletion", accounts::processDeletions);
    }

    private static void guarded(String job, Runnable body) {
        try {
            body.run();
        } catch (RuntimeException e) {
            LOG.warn("Job {} failed: {}", job, e.getMessage());
        }
    }
}
