package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.OfferingRepository;
import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.application.port.WorkItemRepository;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.OnboardingState;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import eu.europa.ec.simpl.domebridge.domain.WorkItem;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;
import tools.jackson.databind.node.ObjectNode;

/** Takes the orders of the GA AI services: publish, align, withdraw (BP-DOME.11, BP-DOME.12, table 3.3). */
@Service
public class OfferingService {

    /** The offering record, and whether the call started new work on it. */
    public record Order(Offering offering, boolean accepted) {}

    private final OfferingRepository offerings;
    private final OnboardingRepository onboardings;
    private final WorkItemRepository workItems;
    private final SchemaService schemas;
    private final PublicationMapper mapper;
    private final DomeCatalogue dome;
    private final DomeProperties properties;
    private final TransactionOperations transaction;
    private final Clock clock;

    OfferingService(
            OfferingRepository offerings,
            OnboardingRepository onboardings,
            WorkItemRepository workItems,
            SchemaService schemas,
            PublicationMapper mapper,
            DomeCatalogue dome,
            DomeProperties properties,
            TransactionOperations transaction,
            Clock clock) {
        this.offerings = offerings;
        this.onboardings = onboardings;
        this.workItems = workItems;
        this.schemas = schemas;
        this.mapper = mapper;
        this.dome = dome;
        this.properties = properties;
        this.transaction = transaction;
        this.clock = clock;
    }

    /**
     * The offering record of an AI service.
     *
     * @throws ProblemException notFound without a record
     */
    public Offering get(String aiServiceId) {
        return offerings.find(aiServiceId).orElseThrow(() -> new ProblemException(ProblemType.NOT_FOUND));
    }

    /** The link to the DOME offering of a record, when DOME has one and its environment is still declared. */
    public Optional<String> linkToDome(Offering offering) {
        return properties
                .environment(offering.environment())
                .filter(environment -> offering.domeOfferingId() != null)
                .map(environment -> dome.linkTo(environment, offering.domeOfferingId()));
    }

    /**
     * Starts the publication of an AI service, or returns the record when this request was already taken.
     *
     * @throws ProblemException invalidState, notOnboarded, mappingFailed or schemaNotLoaded
     */
    public Order publish(String aiServiceId, String version, ObjectNode description, String user) {
        Optional<Offering> known = offerings.find(aiServiceId);
        if (known.isPresent() && known.get().answersPublishOf(version)) {
            return new Order(known.get(), false);
        }
        requireConnected(onboardings.find());
        DomeSchema schema = schemas.require(DomeSchemaType.DOME_PUBLICATION);
        String payload = mapper.map(schema, version, description);
        return transaction.execute(status -> storePublication(aiServiceId, version, payload, user));
    }

    /**
     * Starts the alignment of a published AI service with a change or a new version.
     *
     * @throws ProblemException notFound, invalidState, mappingFailed or schemaNotLoaded
     */
    public Offering align(String aiServiceId, String version, ObjectNode description, String user) {
        Offering known = get(aiServiceId);
        requireOpenForChange(onboardings.find());
        known.requireAlignable();
        DomeSchema schema = schemas.require(DomeSchemaType.DOME_PUBLICATION);
        String payload = mapper.map(schema, version, description);
        return transaction.execute(status -> {
            requireOpenForChange(onboardings.findAndHold());
            Offering aligning = lock(aiServiceId).align(version, clock.instant());
            offerings.update(aligning);
            addWork(WorkItem.Kind.ALIGN, aiServiceId, payload, user);
            return aligning;
        });
    }

    /**
     * Starts the withdrawal of a DOME offering.
     *
     * @throws ProblemException notFound or invalidState
     */
    public Offering withdraw(String aiServiceId, String user) {
        return transaction.execute(status -> {
            Offering withdrawing = lock(aiServiceId).withdraw(clock.instant());
            offerings.update(withdrawing);
            addWork(WorkItem.Kind.WITHDRAW, aiServiceId, null, user);
            return withdrawing;
        });
    }

    private Order storePublication(String aiServiceId, String version, String payload, String user) {
        String environment = requireConnected(onboardings.findAndHold()).environment();
        Offering publishing = Offering.publish(aiServiceId, version, environment, clock.instant());
        if (!offerings.insert(publishing)) {
            Offering known = lock(aiServiceId);
            if (known.answersPublishOf(version)) {
                return new Order(known, false);
            }
            publishing = known.publishAgain(version, environment, clock.instant());
            offerings.update(publishing);
        }
        addWork(WorkItem.Kind.PUBLISH, aiServiceId, payload, user);
        return new Order(publishing, true);
    }

    private Offering lock(String aiServiceId) {
        return offerings.findForUpdate(aiServiceId).orElseThrow(() -> new ProblemException(ProblemType.NOT_FOUND));
    }

    private void addWork(WorkItem.Kind kind, String aiServiceId, String payload, String user) {
        workItems.add(kind, aiServiceId, payload, true, user, TraceContext.correlationId());
    }

    private static Onboarding requireConnected(Optional<Onboarding> onboarding) {
        return onboarding
                .filter(found -> found.state() == OnboardingState.CONNECTED)
                .orElseThrow(() -> new ProblemException(ProblemType.NOT_ONBOARDED));
    }

    private static void requireOpenForChange(Optional<Onboarding> onboarding) {
        if (onboarding
                .filter(found -> found.state() == OnboardingState.CONNECTED)
                .isEmpty()) {
            throw new ProblemException(ProblemType.INVALID_STATE, "The onboarding is not CONNECTED");
        }
    }
}
