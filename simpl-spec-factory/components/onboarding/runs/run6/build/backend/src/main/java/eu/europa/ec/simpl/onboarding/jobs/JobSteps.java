package eu.europa.ec.simpl.onboarding.jobs;

import eu.europa.ec.simpl.onboarding.client.KeycloakClient;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.AccountDeletionEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.repo.AccountDeletionRepository;
import eu.europa.ec.simpl.onboarding.repo.RequestRepository;
import eu.europa.ec.simpl.onboarding.service.BusinessLog;
import eu.europa.ec.simpl.onboarding.service.BusinessLog.Actor;
import eu.europa.ec.simpl.onboarding.service.EvaluationService;
import eu.europa.ec.simpl.onboarding.service.Lifecycle;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** One item of a job, each in its own transaction. */
@Component
public class JobSteps {

    public static final String EXPIRY_CAUSE = "Closed due to inactivity";

    private final JdbcTemplate jdbc;
    private final RequestRepository requests;
    private final AccountDeletionRepository deletions;
    private final EvaluationService evaluation;
    private final Lifecycle lifecycle;
    private final BusinessLog log;
    private final KeycloakClient keycloak;
    private final OnboardingProperties props;

    public JobSteps(
            JdbcTemplate jdbc,
            RequestRepository requests,
            AccountDeletionRepository deletions,
            EvaluationService evaluation,
            Lifecycle lifecycle,
            BusinessLog log,
            KeycloakClient keycloak,
            OnboardingProperties props) {
        this.jdbc = jdbc;
        this.requests = requests;
        this.deletions = deletions;
        this.evaluation = evaluation;
        this.lifecycle = lifecycle;
        this.log = log;
        this.keycloak = keycloak;
        this.props = props;
    }

    public Instant now() {
        return lifecycle.now();
    }

    private double hourSeconds() {
        return props.expiryHourLength().toNanos() / 1_000_000_000.0;
    }

    /** IN_PROGRESS requests whose timeframe has run out (D12: 0 expires at the next run; YEAR = 365.2425 days). */
    public List<UUID> expiredAfter(UUID after, Instant now) {
        return jdbc.queryForList(
                "select id from onboarding_request where status = 'IN_PROGRESS' and id > ?"
                        + " and last_status_update_at + make_interval(secs => expiration_timeframe * ? *"
                        + " case expiration_unit when 'HOUR' then 1.0 when 'DAY' then 24.0 else 8765.82 end) <= ?"
                        + " order by id limit ?",
                UUID.class,
                after,
                hourSeconds(),
                Timestamp.from(now),
                props.jobPageSize());
    }

    @Transactional
    public boolean expire(UUID id, Instant now) {
        RequestEntity r = requests.findById(id).orElse(null);
        if (r == null || r.status != RequestStatus.IN_PROGRESS) {
            return false;
        }
        Instant deadline =
                r.lastStatusUpdateAt.plus(r.expirationUnit.length(r.expirationTimeframe, props.expiryHourLength()));
        if (deadline.isAfter(now)) {
            return false;
        }
        r.rejectionCause = EXPIRY_CAUSE;
        lifecycle.move(r, RequestStatus.REJECTED, Actor.SYSTEM);
        requests.saveAndFlush(r);
        return true;
    }

    public List<UUID> stuckAfter(UUID after, Instant before) {
        return jdbc.queryForList(
                "select id from onboarding_request where status = 'EVALUATING' and id > ?"
                        + " and last_status_update_at < ? order by id limit ?",
                UUID.class,
                after,
                Timestamp.from(before),
                props.jobPageSize());
    }

    @Transactional
    public boolean recover(UUID id, Instant before) {
        return evaluation.recoverStuck(id, before);
    }

    public List<UUID> retentionAfter(UUID after, Instant before) {
        return jdbc.queryForList(
                "select id from onboarding_request where status = 'REJECTED' and id > ?"
                        + " and last_status_update_at < ? order by id limit ?",
                UUID.class,
                after,
                Timestamp.from(before),
                props.jobPageSize());
    }

    /**
     * Deletes one old REJECTED request (D13). When it is the applicant's last request, the Keycloak account goes first;
     * if that fails nothing is deleted and the next run tries again.
     */
    @Transactional
    public boolean retain(UUID id, Instant before) {
        RequestEntity r = requests.findById(id).orElse(null);
        if (r == null || r.status != RequestStatus.REJECTED || !r.lastStatusUpdateAt.isBefore(before)) {
            return false;
        }
        boolean last = requests.countByApplicantSub(r.applicantSub) == 1;
        boolean accountDeleted = false;
        if (last && isApplicantRealm(r.applicantRealm)) {
            keycloak.deleteUser(props.applicantRealm(), r.applicantSub);
            accountDeleted = true;
        }
        log.deleted(Actor.SYSTEM, r);
        requests.delete(r);
        requests.flush();
        if (accountDeleted) {
            log.accountDeleted(r.applicantSub);
        }
        return true;
    }

    public List<String> accountsAfter(String after) {
        return jdbc.queryForList(
                "select sub from account_deletion where sub > ? order by sub limit ?",
                String.class,
                after,
                props.jobPageSize());
    }

    /** DELETE /user, second half (D13): the open requests go, then the Keycloak account. */
    @Transactional
    public boolean deleteAccount(String sub) {
        AccountDeletionEntity a = deletions.findById(sub).orElse(null);
        if (a == null) {
            return false;
        }
        for (UUID id : requests.idsOfApplicantInStatuses(
                sub, List.of(RequestStatus.IN_PROGRESS, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW))) {
            requests.findById(id).ifPresent(r -> {
                log.deleted(Actor.SYSTEM, r);
                requests.delete(r);
            });
        }
        requests.flush();
        if (isApplicantRealm(a.realm)) {
            keycloak.deleteUser(props.applicantRealm(), sub);
        }
        deletions.delete(a);
        deletions.flush();
        log.accountDeleted(sub);
        return true;
    }

    @Transactional
    public void markAccountAttempt(String sub) {
        deletions.findById(sub).ifPresent(a -> {
            a.attempts++;
            a.lastAttemptAt = lifecycle.now();
        });
    }

    private boolean isApplicantRealm(String realm) {
        return realm == null || realm.equals(props.applicantRealm());
    }
}
