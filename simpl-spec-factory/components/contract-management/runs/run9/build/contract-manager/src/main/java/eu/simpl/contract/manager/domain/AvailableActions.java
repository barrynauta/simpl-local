package eu.simpl.contract.manager.domain;

import java.util.ArrayList;
import java.util.List;

/** The availableActions of D21 for a caller: empty without CONTRACT_WRITE. */
public final class AvailableActions {

    public static final String ACCEPT_OFFER = "ACCEPT_OFFER";
    public static final String REJECT_OFFER = "REJECT_OFFER";
    public static final String UPDATE_CONSENT = "UPDATE_CONSENT";

    private AvailableActions() {}

    public static List<String> of(UsageContract contract, boolean canWrite, boolean consentPresent) {
        List<String> actions = new ArrayList<>();
        if (!canWrite) {
            return actions;
        }
        if (contract.side == Side.CONSUMER
                && contract.lifecycleStatus == LifecycleStatus.PENDING
                && contract.offerStatus == OfferStatus.CREATED
                && contract.establishmentStatus == EstablishmentStatus.CREATED) {
            actions.add(ACCEPT_OFFER);
            actions.add(REJECT_OFFER);
        }
        LifecycleState state = new LifecycleState(contract.lifecycleStatus, contract.processStatus);
        LifecycleRules.allowed(contract.side, state).forEach(action -> actions.add(action.name()));
        if (contract.side == Side.PROVIDER && consentPresent) {
            actions.add(UPDATE_CONSENT);
        }
        return actions;
    }
}
