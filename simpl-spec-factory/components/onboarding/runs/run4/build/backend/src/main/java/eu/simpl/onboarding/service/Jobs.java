package eu.simpl.onboarding.service;

import eu.simpl.onboarding.client.KeycloakAdmin;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.AccountDeletion;
import eu.simpl.onboarding.domain.AccountDeletionRepository;
import eu.simpl.onboarding.domain.OnboardingRequest;
import eu.simpl.onboarding.domain.OnboardingRequestRepository;
import eu.simpl.onboarding.domain.RequestStatus;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.logging.TraceContext;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Background jobs: expiry of idle requests (D12), stuck evaluations (D8), retention of rejected requests and
 * deletion of marked accounts (D13). Each run takes a PostgreSQL advisory lock, so with several replicas only
 * one runs a job at a time. A failing run is logged and tried again at the next interval.
 */
@Component
public class Jobs {

    private static final Logger LOG = LoggerFactory.getLogger(Jobs.class);
    private static final long LOCK_EXPIRY = 0x0B0A_0001L;
    private static final long LOCK_STUCK = 0x0B0A_0002L;
    private static final long LOCK_RETENTION = 0x0B0A_0003L;
    private static final long LOCK_ACCOUNTS = 0x0B0A_0004L;

    private final OnboardingRequestRepository requests;
    private final AccountDeletionRepository accountDeletions;
    private final RequestService requestService;
    private final EvaluationService evaluation;
    private final KeycloakAdmin keycloak;
    private final BusinessLog businessLog;
    private final OnboardingProperties props;
    private final DataSource dataSource;
    private final TransactionTemplate tx;

    public Jobs(OnboardingRequestRepository requests, AccountDeletionRepository accountDeletions,
                RequestService requestService, EvaluationService evaluation, KeycloakAdmin keycloak,
                BusinessLog businessLog, OnboardingProperties props, DataSource dataSource, PlatformTransactionManager tm) {
        this.requests = requests;
        this.accountDeletions = accountDeletions;
        this.requestService = requestService;
        this.evaluation = evaluation;
        this.keycloak = keycloak;
        this.businessLog = businessLog;
        this.props = props;
        this.dataSource = dataSource;
        this.tx = new TransactionTemplate(tm);
    }

    /**
     * Runs body while holding a session advisory lock on one dedicated connection; skips the run when another
     * replica holds it. The body itself uses other pooled connections.
     */
    private void locked(String name, long lock, Runnable body) {
        TraceContext.startNew();
        try (Connection c = dataSource.getConnection()) {
            if (!advisory(c, "select pg_try_advisory_lock(?)", lock)) {
                return;
            }
            try {
                body.run();
            } finally {
                advisory(c, "select pg_advisory_unlock(?)", lock);
            }
        } catch (SQLException | RuntimeException e) {
            LOG.atWarn().addKeyValue("job", name).addKeyValue("reason", e.getClass().getSimpleName()).setCause(e)
                    .log("Job run failed");
        } finally {
            TraceContext.clear();
        }
    }

    private static boolean advisory(Connection c, String sql, long lock) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, lock);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean(1);
            }
        }
    }

    @Scheduled(fixedDelayString = "${onboarding.expiry-job-interval}", initialDelayString = "PT10S")
    public void expire() {
        locked("expiry", LOCK_EXPIRY, () -> {
            Instant now = Instant.now();
            for (OnboardingRequest r : requests.findByStatus(RequestStatus.IN_PROGRESS)) {
                if (r.expirationTimeframe <= 0 || r.expirationUnit == null) {
                    continue;
                }
                Duration d = r.expirationUnit.of(r.expirationTimeframe, props.expiryHourLength());
                if (r.lastStatusUpdateAt.plus(d).isBefore(now)) {
                    each("expiry", r.id, () -> tx.executeWithoutResult(s -> {
                        OnboardingRequest fresh = requests.findById(r.id).orElse(null);
                        if (fresh != null && fresh.status == RequestStatus.IN_PROGRESS) {
                            fresh.rejectionCause = RequestService.EXPIRED_CAUSE;
                            requestService.changeStatus(fresh, RequestStatus.REJECTED, null);
                        }
                    }));
                }
            }
        });
    }

    @Scheduled(fixedDelayString = "${onboarding.stuck-job-interval}", initialDelayString = "PT15S")
    public void stuck() {
        locked("stuck-evaluation", LOCK_STUCK, () -> {
            Instant limit = Instant.now().minus(props.evaluationTimeout());
            for (OnboardingRequest r : requests.findByStatusAndLastStatusUpdateAtBefore(RequestStatus.EVALUATING, limit)) {
                each("stuck-evaluation", r.id, () -> evaluation.recover(r.id));
            }
        });
    }

    @Scheduled(fixedDelayString = "${onboarding.retention-job-interval}", initialDelayString = "PT20S")
    public void retention() {
        locked("retention", LOCK_RETENTION, () -> {
            Instant limit = Instant.now().minus(props.retentionPeriod());
            for (OnboardingRequest r : requests.findByStatusAndLastStatusUpdateAtBefore(RequestStatus.REJECTED, limit)) {
                each("retention", r.id, () -> {
                    boolean onlyRequest = requests.findByApplicantId(r.applicantId).stream()
                            .allMatch(o -> o.id.equals(r.id));
                    if (onlyRequest) {
                        keycloak.deleteApplicant(r.applicantId);
                        logAccountDeleted(r.applicantId);
                    }
                    tx.executeWithoutResult(s -> requests.findById(r.id).ifPresent(x -> requestService.purge(x, null)));
                });
            }
        });
    }

    @Scheduled(fixedDelayString = "${onboarding.account-deletion-job-interval}", initialDelayString = "PT5S")
    public void deleteAccounts() {
        locked("account-deletion", LOCK_ACCOUNTS, () -> {
            for (AccountDeletion a : accountDeletions.findAll()) {
                each("account-deletion", null, () -> {
                    tx.executeWithoutResult(s -> {
                        for (OnboardingRequest r : requests.findByApplicantId(a.applicantId)) {
                            if (!r.status.isFinal()) {
                                requestService.purge(r, null);
                            }
                        }
                    });
                    keycloak.deleteApplicant(a.applicantId);
                    tx.executeWithoutResult(s -> accountDeletions.deleteById(a.applicantId));
                    logAccountDeleted(a.applicantId);
                });
            }
        });
    }

    private void logAccountDeleted(String applicantId) {
        businessLog.record(BusinessLog.ACCOUNT_DELETED).system()
                .with("applicant_account_id", applicantId)
                .write();
    }

    private static void each(String job, UUID id, Runnable r) {
        try {
            r.run();
        } catch (RuntimeException e) {
            LOG.atWarn().addKeyValue("job", job).addKeyValue("onboardingRequestId", id)
                    .addKeyValue("reason", e.getClass().getSimpleName()).setCause(e).log("Job item failed");
        }
    }

    /** DELETE /user (D13): marks the account; the job deletes it. */
    public void markForDeletion(String applicantId) {
        tx.executeWithoutResult(s -> {
            if (!accountDeletions.existsById(applicantId)) {
                AccountDeletion a = new AccountDeletion();
                a.applicantId = applicantId;
                a.requestedAt = Instant.now();
                accountDeletions.save(a);
            }
        });
    }
}
