package eu.simpl.contract.manager.domain;

import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.domain.Enums.LifecycleStatus;
import eu.simpl.contract.manager.domain.Enums.OfferStatus;
import eu.simpl.contract.manager.domain.Enums.Side;
import java.util.ArrayList;
import java.util.List;

/** availableActions of D21: what the calling user may do now. Empty without CONTRACT_WRITE. */
public final class AvailableActions {
    public static final String ACCEPT_OFFER = "ACCEPT_OFFER";
    public static final String REJECT_OFFER = "REJECT_OFFER";
    public static final String UPDATE_CONSENT = "UPDATE_CONSENT";

    private AvailableActions() {}

    public static List<String> of(UsageContract c, boolean canWrite, boolean consentPresent) {
        List<String> out = new ArrayList<>();
        if (!canWrite) {
            return out;
        }
        if (c.side == Side.CONSUMER
                && c.lifecycleStatus == LifecycleStatus.PENDING
                && c.offerStatus == OfferStatus.CREATED) {
            out.add(ACCEPT_OFFER);
            out.add(REJECT_OFFER);
        }
        if (c.establishmentStatus == Enums.EstablishmentStatus.FINALIZED) {
            LifecycleRules.State state = new LifecycleRules.State(c.lifecycleStatus, c.processStatus);
            for (LifecycleAction a : LifecycleAction.values()) {
                if (LifecycleRules.acting(c.side, state, a).isPresent()) {
                    out.add(a.name());
                }
            }
        }
        if (c.side == Side.PROVIDER && consentPresent) {
            out.add(UPDATE_CONSENT);
        }
        return out;
    }
}
