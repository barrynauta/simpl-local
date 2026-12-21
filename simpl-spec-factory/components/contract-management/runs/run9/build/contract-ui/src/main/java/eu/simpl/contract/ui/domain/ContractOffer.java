package eu.simpl.contract.ui.domain;

import java.time.Duration;
import java.time.Instant;

/** The stored presentation of a usage contract offer (D9); its status is a copy of the Contract Manager's (D3). */
public record ContractOffer(
        String contractNegotiationId,
        String humanReadable,
        String hash,
        OfferStatus status,
        Instant createdDate,
        Instant lastUpdatedDate,
        long version) {

    /** The offer timed out: still CREATED and its age at or over the timeout (D15). */
    public boolean timedOut(Instant now, Duration timeout) {
        return status == OfferStatus.CREATED && !createdDate.plus(timeout).isAfter(now);
    }

    /** The decision maps to the Contract Manager operation of D8. */
    public static String managerOperation(OfferStatus decision) {
        return switch (decision) {
            case ACCEPTED -> "accept";
            case REJECTED, TERMINATED -> "reject";
            case CREATED -> throw new IllegalArgumentException("CREATED is not a decision");
        };
    }
}
