package eu.simpl.contract.ui.domain;

import java.time.Duration;
import java.time.Instant;

/**
 * The stored presentation of a usage contract offer (D9).
 *
 * @param contractNegotiationId identity (D2)
 * @param humanReadable human-readable version
 * @param hash offer hash
 * @param status copy of the offer status
 * @param createdDate receipt time
 * @param lastUpdatedDate last change
 */
public record ContractOffer(
        String contractNegotiationId,
        String humanReadable,
        String hash,
        OfferStatus status,
        Instant createdDate,
        Instant lastUpdatedDate) {

    /**
     * Tells whether the offer timeout ends this offer now (D15: CREATED and age at or over the timeout).
     *
     * @param now current time
     * @param timeout offer timeout
     * @return true when it is due
     */
    public boolean timedOut(Instant now, Duration timeout) {
        return status == OfferStatus.CREATED && !createdDate.plus(timeout).isAfter(now);
    }

    /**
     * The copy status after the user's decision (D8).
     *
     * @param operation ACCEPTED or REJECTED
     * @return the Contract Manager operation name
     */
    public static String managerOperation(OfferStatus operation) {
        return operation == OfferStatus.ACCEPTED ? "accept" : "reject";
    }
}
