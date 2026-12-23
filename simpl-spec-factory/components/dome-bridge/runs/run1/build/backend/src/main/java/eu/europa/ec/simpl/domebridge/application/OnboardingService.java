package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.DomeAccess.CredentialsUnavailableException;
import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue.Caller;
import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore;
import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.OnboardingDecision;
import eu.europa.ec.simpl.domebridge.domain.OnboardingProfile;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import eu.europa.ec.simpl.domebridge.domain.PublicationConnection;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

/** The onboarding of the data space into DOME, from request to deactivation (BP-DOME.06 to BP-DOME.10). */
@Service
public class OnboardingService {

    /** A prepared answer to a clarification request; the Federation Manager sends it to DOME (Q14). */
    public record Correction(int onboardingVersion, String message, List<String> documentRefs, Instant preparedAt) {}

    private static final Logger LOG = LoggerFactory.getLogger(OnboardingService.class);
    private static final Set<Integer> CREDENTIALS_REFUSED = Set.of(400, 401, 403);

    private final OnboardingRepository onboardings;
    private final WorkItemRepository workItems;
    private final SecretStore secrets;
    private final DomeAccess access;
    private final SchemaService schemas;
    private final DomeProperties properties;
    private final TransactionOperations transaction;
    private final Clock clock;

    OnboardingService(
            OnboardingRepository onboardings,
            WorkItemRepository workItems,
            SecretStore secrets,
            DomeAccess access,
            SchemaService schemas,
            DomeProperties properties,
            TransactionOperations transaction,
            Clock clock) {
        this.onboardings = onboardings;
        this.workItems = workItems;
        this.secrets = secrets;
        this.access = access;
        this.schemas = schemas;
        this.properties = properties;
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * The onboarding of the data space.
     *
     * @throws ProblemException notFound when there never was a request
     */
    public Onboarding get() {
        return onboardings.find().orElseThrow(() -> new ProblemException(ProblemType.NOT_FOUND));
    }

    /**
     * Requests the onboarding, for the first time or again after the former one ended.
     *
     * @throws ProblemException invalidState or unknownEnvironment
     */
    public Onboarding request(String environment, OnboardingProfile profile) {
        Optional<Onboarding> former = onboardings.find();
        Onboarding requested = former.map(o -> o.requestAgain(environment, profile, clock.instant()))
                .orElseGet(() -> Onboarding.request(environment, profile, clock.instant()));
        if (properties.environment(environment).isEmpty()) {
            throw new ProblemException(ProblemType.UNKNOWN_ENVIRONMENT);
        }
        boolean stored = former.isPresent() ? onboardings.update(requested) : onboardings.insert(requested);
        if (!stored) {
            throw new ProblemException(ProblemType.INVALID_STATE, "Another request came first");
        }
        return requested;
    }

    /**
     * Prepares the answer to a clarification request of DOME; nothing is stored or sent.
     *
     * @throws ProblemException notFound or invalidState
     */
    public Correction prepareCorrection(String message, List<String> documentRefs) {
        Onboarding onboarding = get();
        onboarding.requireClarificationRequested();
        return new Correction(onboarding.version(), message, documentRefs, clock.instant());
    }

    /**
     * Withdraws a request DOME has not decided.
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch or invalidState
     */
    public Onboarding withdraw(String ifMatch) {
        return change(ifMatch, onboarding -> onboarding.withdraw(clock.instant()));
    }

    /**
     * Records the decision of DOME.
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch or invalidState
     */
    public Onboarding recordDecision(String ifMatch, OnboardingDecision decision) {
        return change(ifMatch, onboarding -> onboarding.decide(decision, clock.instant()));
    }

    /**
     * Prepares a change of the profile.
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch, invalidState or badRequest
     */
    public Onboarding prepareProfileChange(String ifMatch, Map<String, String> patch) {
        return change(ifMatch, onboarding -> onboarding.prepareProfileChange(patch, clock.instant()));
    }

    /**
     * Records the answer of DOME to the pending profile change.
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch or invalidState
     */
    public Onboarding recordProfileDecision(String ifMatch, boolean confirmed, String note) {
        return change(ifMatch, onboarding -> onboarding.decideProfileChange(confirmed, note, clock.instant()));
    }

    /**
     * Connects the data space with the credentials in a secret, after a check at the token endpoint when the
     * environment has one (DOME-R14, DOME-R15).
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch, invalidState, unknownSecretReference,
     *     credentialsRefused, domeError, domeUnavailable or schemaNotLoaded
     */
    public Onboarding connect(String ifMatch, String secretName) {
        return change(ifMatch, onboarding -> {
            onboarding.requireConnectable();
            Map<String, String> secret = secrets.read(secretName)
                    .orElseThrow(() -> new ProblemException(ProblemType.UNKNOWN_SECRET_REFERENCE));
            checkCredentials(onboarding.environment(), secret);
            String schemaVersion = schemas.load(DomeSchemaType.DOME_PUBLICATION).version();
            return onboarding.connect(new PublicationConnection(secretName, schemaVersion), clock.instant());
        });
    }

    /**
     * Starts the deactivation; the work item withdraws the live offerings first (DOME-R17).
     *
     * @throws ProblemException notFound, versionRequired, versionMismatch or invalidState
     */
    public Onboarding deactivate(String ifMatch, String user) {
        return transaction.execute(status -> {
            Onboarding deactivating = change(ifMatch, onboarding -> onboarding.startDeactivation(clock.instant()));
            workItems.add(WorkItem.Kind.DEACTIVATE, null, null, true, user, TraceContext.correlationId());
            return deactivating;
        });
    }

    private Onboarding change(String ifMatch, UnaryOperator<Onboarding> transition) {
        Onboarding stored = get();
        IfMatch.require(ifMatch, stored.version());
        Onboarding changed = transition.apply(stored);
        IfMatch.requireWritten(onboardings.update(changed));
        return changed;
    }

    private void checkCredentials(String environmentName, Map<String, String> secret) {
        DomeProperties.Environment environment = properties
                .environment(environmentName)
                .orElseThrow(() ->
                        new IllegalStateException("DOME environment " + environmentName + " is no longer declared"));
        if (environment.tokenUrl() == null) {
            return;
        }
        try {
            access.requestToken(environment, secret, Caller.REQUEST);
        } catch (CredentialsUnavailableException e) {
            LOG.warn("The credential secret cannot be used: {}", e.getMessage());
            throw new ProblemException(ProblemType.CREDENTIALS_REFUSED);
        } catch (DomeException.Rejection e) {
            LOG.warn("DOME refused the token request with status {}", e.status());
            throw new ProblemException(
                    CREDENTIALS_REFUSED.contains(e.status())
                            ? ProblemType.CREDENTIALS_REFUSED
                            : ProblemType.DOME_ERROR);
        } catch (DomeException e) {
            throw DomeProblems.of(e);
        }
    }
}
