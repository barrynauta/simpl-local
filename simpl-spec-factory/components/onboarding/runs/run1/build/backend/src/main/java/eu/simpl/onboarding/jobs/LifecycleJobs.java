package eu.simpl.onboarding.jobs;

import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.ExpiryPolicy;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.RequestStateMachine.Transition;
import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.integration.KeycloakAdminClient;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.AccountDeletionEntity;
import eu.simpl.onboarding.persistence.AccountDeletionRepository;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.persistence.RuleExecutionEntity;
import eu.simpl.onboarding.request.RequestMapper;
import eu.simpl.onboarding.request.RequestService;
import eu.simpl.onboarding.request.StatusChanger;
import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The four background jobs (decisions D7, D12, D13, Q7): expiry, stuck evaluation, retention and account deletion. Each
 * item is handled in its own transaction, so a failing item never leaves a half-done change (SIMPL-12206/AC3).
 */
@Component
public class LifecycleJobs {

    private static final Logger LOG = LoggerFactory.getLogger(LifecycleJobs.class);
    private static final int BATCH = 200;
    private static final long EXPIRY_LOCK = 7_100_001L;
    private static final long STUCK_LOCK = 7_100_002L;
    private static final long RETENTION_LOCK = 7_100_003L;
    private static final long ACCOUNT_LOCK = 7_100_004L;

    private final JobRunner runner;
    private final RequestRepository requests;
    private final AccountDeletionRepository deletions;
    private final RequestService requestService;
    private final StatusChanger statusChanger;
    private final RequestMapper mapper;
    private final KeycloakAdminClient keycloak;
    private final BusinessLog businessLog;
    private final OnboardingProperties properties;
    private final TransactionTemplate tx;
    private final Clock clock;

    @SuppressWarnings("java:S107")
    public LifecycleJobs(
            JobRunner runner,
            RequestRepository requests,
            AccountDeletionRepository deletions,
            RequestService requestService,
            StatusChanger statusChanger,
            RequestMapper mapper,
            KeycloakAdminClient keycloak,
            BusinessLog businessLog,
            OnboardingProperties properties,
            TransactionTemplate tx,
            Clock clock) {
        this.runner = runner;
        this.requests = requests;
        this.deletions = deletions;
        this.requestService = requestService;
        this.statusChanger = statusChanger;
        this.mapper = mapper;
        this.keycloak = keycloak;
        this.businessLog = businessLog;
        this.properties = properties;
        this.tx = tx;
        this.clock = clock;
    }

    // ------------------------------------------------------------ expiry (D12)

    @Scheduled(initialDelayString = "PT5S", fixedDelayString = "${onboarding.expiry-job-interval:PT5M}")
    public void expiry() {
        runner.run("expiry", EXPIRY_LOCK, this::expireAll);
    }

    int expireAll() {
        long hourMillis = properties.expiryHourLength().toMillis();
        List<UUID> ids = requests.findExpiredIds(clock.instant(), hourMillis);
        int handled = 0;
        for (UUID id : ids) {
            handled += item(() -> tx.execute(status -> expire(id)));
        }
        return handled;
    }

    private boolean expire(UUID id) {
        RequestEntity request = requests.findById(id).orElse(null);
        if (request == null || request.getStatus() != OnboardingStatus.IN_PROGRESS) {
            return false;
        }
        boolean expired = ExpiryPolicy.isExpired(
                request.getStatus(),
                request.getLastStatusUpdateAt(),
                request.getExpirationTimeframe(),
                request.getExpirationUnit(),
                properties.expiryHourLength(),
                clock.instant());
        if (!expired) {
            return false;
        }
        request.setRejectionCause(ExpiryPolicy.EXPIRY_CAUSE);
        statusChanger.apply(request, Transition.EXPIRE, BusinessLog.Actor.system());
        return true;
    }

    // ------------------------------------------------------------ stuck evaluation (D7, Q7)

    @Scheduled(initialDelayString = "PT5S", fixedDelayString = "${onboarding.stuck-job-interval:PT5M}")
    public void stuckEvaluations() {
        runner.run("stuckEvaluation", STUCK_LOCK, this::recoverStuck);
    }

    int recoverStuck() {
        Instant before = clock.instant().minus(properties.evaluationTimeout());
        List<UUID> ids =
                requests.findIdsByStatusChangedBefore(OnboardingStatus.EVALUATING, before, PageRequest.of(0, BATCH));
        int handled = 0;
        for (UUID id : ids) {
            handled += item(() -> tx.execute(status -> recover(id, before)));
        }
        return handled;
    }

    private boolean recover(UUID id, Instant before) {
        RequestEntity request = requests.findById(id).orElse(null);
        if (request == null
                || request.getStatus() != OnboardingStatus.EVALUATING
                || !request.getLastStatusUpdateAt().isBefore(before)) {
            return false;
        }
        Instant now = clock.instant();
        String remarks = mapper.remarksJson(
                List.of(new RemarkDto("EVALUATION_TIMEOUT", "The evaluation did not finish in time", null)));
        for (RuleExecutionEntity execution : request.getExecutions()) {
            if (!execution.getStatus().isEnded()) {
                execution.finish(RuleExecutionStatus.FAULT, remarks, now);
            }
        }
        statusChanger.apply(request, Transition.STUCK_EVALUATION_TO_REVIEW, BusinessLog.Actor.system());
        return true;
    }

    // ------------------------------------------------------------ retention (D13)

    @Scheduled(initialDelayString = "PT5S", fixedDelayString = "${onboarding.retention-job-interval:PT1H}")
    public void retention() {
        runner.run("retention", RETENTION_LOCK, this::retainAll);
    }

    int retainAll() {
        Instant before = clock.instant().minus(properties.retentionPeriod());
        List<UUID> ids =
                requests.findIdsByStatusChangedBefore(OnboardingStatus.REJECTED, before, PageRequest.of(0, BATCH));
        int handled = 0;
        for (UUID id : ids) {
            handled += item(() -> retain(id, before));
        }
        return handled;
    }

    private boolean retain(UUID id, Instant before) {
        RequestEntity snapshot = tx.execute(status -> requests.findById(id)
                .filter(r -> r.getStatus() == OnboardingStatus.REJECTED
                        && r.getLastStatusUpdateAt().isBefore(before))
                .orElse(null));
        if (snapshot == null) {
            return false;
        }
        boolean lastRequest = requests.countOtherRequests(snapshot.getOwnerSub(), id) == 0;
        if (lastRequest) {
            keycloak.deleteUser(snapshot.getOwnerSub());
            businessLog
                    .entry(BusinessLog.ACCOUNT_DELETED, BusinessLog.Actor.system())
                    .with("onboardingRequestId", id)
                    .with("applicantUsername", snapshot.getApplicantUsername())
                    .log();
        }
        return Boolean.TRUE.equals(tx.execute(status -> requests.findById(id)
                .map(r -> {
                    requestService.remove(r, BusinessLog.Actor.system());
                    return true;
                })
                .orElse(false)));
    }

    // ------------------------------------------------------------ account deletion (D13)

    @Scheduled(initialDelayString = "PT5S", fixedDelayString = "${onboarding.account-deletion-job-interval:PT1M}")
    public void accountDeletions() {
        runner.run("accountDeletion", ACCOUNT_LOCK, this::deleteAccounts);
    }

    int deleteAccounts() {
        int handled = 0;
        for (AccountDeletionEntity mark : deletions.findOldest(PageRequest.of(0, 50))) {
            handled += item(() -> deleteAccount(mark));
        }
        return handled;
    }

    private boolean deleteAccount(AccountDeletionEntity mark) {
        tx.executeWithoutResult(status -> {
            List<RequestEntity> open = requests.findByOwnerSubAndStatusIn(
                    mark.getSub(),
                    EnumSet.of(OnboardingStatus.IN_PROGRESS, OnboardingStatus.EVALUATING, OnboardingStatus.IN_REVIEW));
            open.forEach(r -> requestService.remove(r, BusinessLog.Actor.system()));
        });
        keycloak.deleteUser(mark.getSub());
        tx.executeWithoutResult(status -> deletions.deleteById(mark.getSub()));
        businessLog
                .entry(BusinessLog.ACCOUNT_DELETED, BusinessLog.Actor.system())
                .with("applicantUsername", mark.getUsername())
                .log();
        return true;
    }

    /** Runs one item; a failing item is logged and retried on the next run. */
    private static int item(java.util.function.BooleanSupplier work) {
        try {
            return work.getAsBoolean() ? 1 : 0;
        } catch (ApiException | org.springframework.dao.DataAccessException e) {
            LOG.warn("Job item failed, retried on the next run: {}", e.getMessage());
            return 0;
        }
    }
}
