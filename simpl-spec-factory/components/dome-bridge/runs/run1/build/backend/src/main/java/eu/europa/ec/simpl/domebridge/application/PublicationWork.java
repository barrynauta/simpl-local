package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.DomeAccess.CredentialsUnavailableException;
import eu.europa.ec.simpl.domebridge.application.port.AuditLog;
import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.application.port.OfferingRepository;
import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.OfferingState;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.PublicationConnection;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Does one try of a publication, alignment or withdrawal on DOME and records the result (AD-07). Technical errors are
 * retried with increasing delay, a rejection is not. Before a create is retried, and before FAILED is recorded for a
 * create whose answer was lost, the DOME offering is looked up by its external reference (V22, A17).
 */
@Component
class PublicationWork {

    private static final Logger LOG = LoggerFactory.getLogger(PublicationWork.class);
    private static final Set<Integer> CREDENTIAL_STATUSES = Set.of(401, 403);
    private static final int NOT_FOUND = 404;

    private final OfferingRepository offerings;
    private final OnboardingRepository onboardings;
    private final WorkItemRepository workItems;
    private final DomeCatalogue dome;
    private final DomeAccess access;
    private final AuditLog audit;
    private final TransactionOperations transaction;
    private final DomeProperties properties;
    private final Clock clock;

    PublicationWork(
            OfferingRepository offerings,
            OnboardingRepository onboardings,
            WorkItemRepository workItems,
            DomeCatalogue dome,
            DomeAccess access,
            AuditLog audit,
            TransactionOperations transaction,
            DomeProperties properties,
            Clock clock) {
        this.offerings = offerings;
        this.onboardings = onboardings;
        this.workItems = workItems;
        this.dome = dome;
        this.access = access;
        this.audit = audit;
        this.transaction = transaction;
        this.properties = properties;
        this.clock = clock;
    }

    /** One try of the work. */
    void process(WorkItem item) {
        new Attempt(item).run();
    }

    /** The state of one try: the work item and the offering record as they are stored now. */
    private final class Attempt {

        private WorkItem item;
        private Offering offering;
        private Environment environment;
        private Instant started = clock.instant();

        Attempt(WorkItem item) {
            this.item = item;
        }

        void run() {
            offering = offerings.find(item.aiServiceId()).orElseThrow().withAttempts(item.attempts());
            Optional<Environment> declared = properties.environment(offering.environment());
            if (declared.isEmpty()) {
                fail("the DOME environment " + offering.environment() + " is no longer declared");
                return;
            }
            environment = declared.get();
            save(offering);
            if (item.lookupAttempts() > 0) {
                lookUpBeforeFailed();
                return;
            }
            try {
                work();
            } catch (DomeException.Rejection e) {
                fail(reasonOf(e));
            } catch (CredentialsUnavailableException e) {
                LOG.warn("No DOME credentials for {}: {}", offering.aiServiceId(), e.getMessage(), e);
                fail(e.getMessage());
            } catch (DomeException.CircuitOpen e) {
                postpone(e);
            } catch (DomeException.Technical e) {
                retryOrGiveUp(e.getMessage());
            } catch (LeaseLostException | DataAccessException | TransactionException e) {
                throw e;
            } catch (RuntimeException e) {
                LOG.error("Unexpected error in the work on {}", offering.aiServiceId(), e);
                retryOrGiveUp("internal error of the Bridge");
            }
        }

        private void work() {
            switch (item.kind()) {
                case PUBLISH -> publish();
                case ALIGN -> patchTo(OfferingState.PUBLISHED);
                case WITHDRAW -> withdraw();
                default -> throw new IllegalStateException("Not a publication action: " + item.kind());
            }
        }

        private void publish() {
            if (offering.domeOfferingId() == null && (offering.createUncertain() || item.attempts() > 1)) {
                Optional<String> found = dome.lookUp(environment, offering.aiServiceId());
                if (found.isPresent() && item.createSent()) {
                    succeed(OfferingState.PUBLISHED, found.get());
                    return;
                }
                save(found.map(offering::withDomeOfferingId).orElseGet(() -> offering.withCreateUncertain(false)));
            }
            if (offering.domeOfferingId() == null) {
                create();
            } else {
                patchTo(OfferingState.PUBLISHED);
            }
        }

        private void create() {
            String token = accessToken();
            item = withCreateSent();
            save(offering.withCreateUncertain(true));
            try {
                String id = dome.create(environment, token, offering.aiServiceId(), item.payload());
                succeed(OfferingState.PUBLISHED, id);
            } catch (DomeException.Technical e) {
                if (!e.isAnswerLost()) {
                    save(offering.withCreateUncertain(false));
                }
                throw e;
            } catch (DomeException.Rejection | DomeException.CircuitOpen e) {
                save(offering.withCreateUncertain(false));
                throw e;
            }
        }

        private void patchTo(OfferingState end) {
            dome.patch(environment, accessToken(), offering.domeOfferingId(), item.payload());
            succeed(end, offering.domeOfferingId());
        }

        private void withdraw() {
            if (offering.domeOfferingId() == null) {
                Optional<String> found = dome.lookUp(environment, offering.aiServiceId());
                if (found.isEmpty()) {
                    succeed(OfferingState.WITHDRAWN, null);
                    return;
                }
                save(offering.withDomeOfferingId(found.get()));
            }
            retire();
            succeed(OfferingState.WITHDRAWN, offering.domeOfferingId());
        }

        private void retire() {
            try {
                dome.retire(environment, accessToken(), offering.domeOfferingId());
            } catch (DomeException.Rejection e) {
                if (e.status() != NOT_FOUND) {
                    throw e;
                }
                LOG.info("DOME no longer knows {}: the withdrawal is done", offering.domeOfferingId());
            }
        }

        private String accessToken() {
            String secretName = onboardings
                    .find()
                    .map(Onboarding::connection)
                    .map(PublicationConnection::credentialSecretName)
                    .orElse(null);
            try {
                String token = access.accessToken(environment, secretName);
                save(offering);
                return token;
            } catch (DomeException.Rejection e) {
                throw new CredentialsUnavailableException(credentialsRefused(e), e);
            }
        }

        private void retryOrGiveUp(String error) {
            LOG.warn(
                    "Try {} of {} for {} failed: {}",
                    item.attempts(),
                    item.kind().action(),
                    offering.aiServiceId(),
                    error);
            item = withLastError(error);
            List<Integer> delays = properties.publication().retryDelaysSeconds();
            if (item.attempts() <= delays.size()) {
                releaseAfter(delays.get(item.attempts() - 1));
            } else if (item.kind() == WorkItem.Kind.PUBLISH && offering.createUncertain()) {
                item = withLookupAttempts(1);
                save(offering);
                lookUpBeforeFailed();
            } else {
                fail(error);
            }
        }

        private void lookUpBeforeFailed() {
            started = clock.instant();
            try {
                Optional<String> found = dome.lookUp(environment, offering.aiServiceId());
                offering = found.map(offering::withDomeOfferingId).orElseGet(() -> offering.withCreateUncertain(false));
                fail(item.lastError());
            } catch (DomeException.Technical e) {
                List<Integer> delays = properties.publication().retryDelaysSeconds();
                if (item.lookupAttempts() <= delays.size()) {
                    releaseAfter(delays.get(item.lookupAttempts() - 1));
                } else {
                    fail(item.lastError() + "; the look-up in DOME failed too: " + e.getMessage());
                }
            } catch (DomeException.CircuitOpen e) {
                waitForLookUp(e);
            } catch (DomeException.Rejection e) {
                fail(item.lastError() + "; the look-up in DOME failed too: " + e.getMessage());
            }
        }

        /**
         * The result is FAILED already; only the DOME offering id may still be found. So this waits for the circuit
         * only when the remaining delays of the look-up allow it, and then looks up one last time: the work ends within
         * the time bound of D22.
         */
        private void waitForLookUp(DomeException.CircuitOpen open) {
            List<Integer> delays = properties.publication().retryDelaysSeconds();
            int remaining = delays.stream()
                    .skip(item.lookupAttempts() - 1L)
                    .mapToInt(Integer::intValue)
                    .sum();
            if (open.retryAfterSeconds() > remaining) {
                fail(item.lastError() + "; the look-up in DOME was not possible: " + open.getMessage());
                return;
            }
            item = withLookupAttempts(delays.size());
            release(Duration.ofSeconds(open.retryAfterSeconds()));
        }

        /** A call that never left is not a try: it moves to the moment the circuit lets calls through. */
        private void postpone(DomeException.CircuitOpen open) {
            item = withAttempts(item.attempts() - 1);
            release(Duration.ofSeconds(open.retryAfterSeconds()));
        }

        private void succeed(OfferingState end, String domeOfferingId) {
            finish(offering.succeed(end, domeOfferingId, clock.instant()), AuditLog.Result.SUCCESS);
        }

        private void fail(String reason) {
            finish(offering.fail(reason, offering.createUncertain(), clock.instant()), AuditLog.Result.FAILURE);
        }

        private void finish(Offering end, AuditLog.Result result) {
            transaction.executeWithoutResult(status -> {
                requireLease(workItems.remove(item));
                offerings.update(end);
            });
            LOG.info("{} for {} ended: {}", item.kind().action(), end.aiServiceId(), end.state());
            if (item.audited()) {
                audit.record(item.requestedBy(), item.kind().action(), end.aiServiceId(), result);
            }
        }

        private void save(Offering changed) {
            transaction.executeWithoutResult(status -> {
                requireLease(
                        workItems.saveProgress(item, properties.publication().lease()));
                offerings.update(changed);
            });
            offering = changed;
        }

        /** The delay runs from the start of the try, so that slow answers do not stretch the time bound (D22). */
        private void releaseAfter(int delaySeconds) {
            Duration left = Duration.ofSeconds(delaySeconds).minus(Duration.between(started, clock.instant()));
            release(left.isNegative() ? Duration.ZERO : left);
        }

        private void release(Duration delay) {
            requireLease(workItems.release(item, delay));
        }

        private WorkItem withCreateSent() {
            return copy(item.attempts(), item.lookupAttempts(), true, item.lastError());
        }

        private WorkItem withLastError(String error) {
            return copy(item.attempts(), item.lookupAttempts(), item.createSent(), error);
        }

        private WorkItem withLookupAttempts(int lookupAttempts) {
            return copy(item.attempts(), lookupAttempts, item.createSent(), item.lastError());
        }

        private WorkItem withAttempts(int attempts) {
            return copy(attempts, item.lookupAttempts(), item.createSent(), item.lastError());
        }

        private WorkItem copy(int attempts, int lookupAttempts, boolean createSent, String lastError) {
            return new WorkItem(
                    item.id(),
                    item.kind(),
                    item.aiServiceId(),
                    item.payload(),
                    attempts,
                    lookupAttempts,
                    createSent,
                    lastError,
                    item.sweepStarted(),
                    item.audited(),
                    item.requestedBy(),
                    item.correlationId(),
                    item.leaseOwner());
        }
    }

    private static void requireLease(boolean held) {
        if (!held) {
            throw new LeaseLostException();
        }
    }

    private static String reasonOf(DomeException.Rejection rejection) {
        if (CREDENTIAL_STATUSES.contains(rejection.status())) {
            return credentialsRefused(rejection);
        }
        if (rejection.status() == NOT_FOUND) {
            return "offering unknown in DOME (404)";
        }
        return rejection.getMessage();
    }

    private static String credentialsRefused(DomeException.Rejection rejection) {
        return "DOME refused the credentials of the data space (" + rejection.status() + ")"
                + (rejection.reason().isBlank() ? "" : ": " + rejection.reason());
    }
}
