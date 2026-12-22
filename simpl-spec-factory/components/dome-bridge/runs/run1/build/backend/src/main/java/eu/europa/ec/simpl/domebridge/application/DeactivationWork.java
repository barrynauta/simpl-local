package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.AuditLog;
import eu.europa.ec.simpl.domebridge.application.port.OfferingRepository;
import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore.SecretStoreException;
import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.PublicationConnection;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionOperations;

/**
 * Deactivates the onboarding step by step (section 4.6): waits for offerings in work, orders the withdrawal of every
 * other live one, waits again, and then either ends the onboarding or reports what remains. Each step is stored, so
 * another replica can go on from it (D19).
 */
@Component
class DeactivationWork {

    private static final Logger LOG = LoggerFactory.getLogger(DeactivationWork.class);

    private final OnboardingRepository onboardings;
    private final OfferingRepository offerings;
    private final WorkItemRepository workItems;
    private final SecretStore secrets;
    private final AuditLog audit;
    private final TransactionOperations transaction;
    private final DomeProperties properties;
    private final Clock clock;

    DeactivationWork(
            OnboardingRepository onboardings,
            OfferingRepository offerings,
            WorkItemRepository workItems,
            SecretStore secrets,
            AuditLog audit,
            TransactionOperations transaction,
            DomeProperties properties,
            Clock clock) {
        this.onboardings = onboardings;
        this.offerings = offerings;
        this.workItems = workItems;
        this.secrets = secrets;
        this.audit = audit;
        this.transaction = transaction;
        this.properties = properties;
        this.clock = clock;
    }

    private enum Step {
        WAIT,
        FAILED,
        ALL_WITHDRAWN
    }

    /** Takes the next step. */
    void process(WorkItem item) {
        Step step = transaction.execute(status -> nextStep(item));
        if (step == Step.ALL_WITHDRAWN) {
            end(item);
        } else if (step == Step.FAILED) {
            audit.record(item.requestedBy(), item.kind().action(), "onboarding", AuditLog.Result.FAILURE);
        }
    }

    private Step nextStep(WorkItem item) {
        List<Offering> notWithdrawn = offerings.findNotWithdrawnForUpdate();
        if (notWithdrawn.stream().anyMatch(offering -> offering.state().isInWork())) {
            requireLease(workItems.release(
                    item, Duration.ofMillis(properties.publication().pollMs())));
            return Step.WAIT;
        }
        if (notWithdrawn.isEmpty()) {
            requireLease(workItems.saveProgress(item, properties.publication().lease()));
            return Step.ALL_WITHDRAWN;
        }
        if (item.sweepStarted()) {
            fail(item, notWithdrawn);
            return Step.FAILED;
        }
        orderWithdrawals(item, notWithdrawn);
        return Step.WAIT;
    }

    private void orderWithdrawals(WorkItem item, List<Offering> live) {
        for (Offering offering : live) {
            offerings.update(offering.withdraw(clock.instant()));
            workItems.add(
                    WorkItem.Kind.WITHDRAW,
                    offering.aiServiceId(),
                    null,
                    false,
                    item.requestedBy(),
                    item.correlationId());
        }
        requireLease(workItems.release(
                sweepStarted(item), Duration.ofMillis(properties.publication().pollMs())));
    }

    private void fail(WorkItem item, List<Offering> remaining) {
        List<String> names = remaining.stream().map(Offering::aiServiceId).toList();
        requireLease(workItems.remove(item));
        update(currentOnboarding().failDeactivation(names, clock.instant()));
        LOG.warn("The deactivation stopped: {} live offerings remain", names.size());
    }

    private void end(WorkItem item) {
        boolean removeByHand = !deleteSecret(currentOnboarding().connection());
        transaction.executeWithoutResult(status -> {
            requireLease(workItems.remove(item));
            update(currentOnboarding().endDeactivation(removeByHand, clock.instant()));
        });
        audit.record(item.requestedBy(), item.kind().action(), "onboarding", AuditLog.Result.SUCCESS);
    }

    private boolean deleteSecret(PublicationConnection connection) {
        if (connection == null) {
            return true;
        }
        try {
            secrets.delete(connection.credentialSecretName());
            return true;
        } catch (SecretStoreException e) {
            LOG.warn(
                    "The DOME credential secret {} could not be deleted and must be removed by hand",
                    connection.credentialSecretName(),
                    e);
            return false;
        }
    }

    private Onboarding currentOnboarding() {
        return onboardings.find().orElseThrow();
    }

    private void update(Onboarding onboarding) {
        if (!onboardings.update(onboarding)) {
            throw new IllegalStateException("The onboarding changed while it was DEACTIVATING");
        }
    }

    private static void requireLease(boolean held) {
        if (!held) {
            throw new LeaseLostException();
        }
    }

    private static WorkItem sweepStarted(WorkItem item) {
        return new WorkItem(
                item.id(),
                item.kind(),
                item.aiServiceId(),
                item.payload(),
                item.attempts(),
                item.lookupAttempts(),
                item.createSent(),
                item.lastError(),
                true,
                item.audited(),
                item.requestedBy(),
                item.correlationId(),
                item.leaseOwner());
    }
}
