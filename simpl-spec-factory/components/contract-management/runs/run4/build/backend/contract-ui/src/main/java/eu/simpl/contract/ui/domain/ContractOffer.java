package eu.simpl.contract.ui.domain;

import java.time.Duration;
import java.time.Instant;

/** The stored presentation of a usage contract offer (D9). */
public record ContractOffer(
        String contractNegotiationId,
        String humanReadable,
        String hash,
        OfferStatus status,
        Instant createdDate,
        Instant lastUpdatedDate) {

    public static ContractOffer created(String negotiationId, String humanReadable, String hash, Instant now) {
        return new ContractOffer(negotiationId, humanReadable, hash, OfferStatus.CREATED, now, now);
    }

    public boolean isOpen() {
        return status == OfferStatus.CREATED;
    }

    /** D15: an open offer whose age is at or over the timeout. */
    public boolean timedOut(Instant now, Duration timeout) {
        return isOpen() && !createdDate.plus(timeout).isAfter(now);
    }

    public ContractOffer withStatus(OfferStatus next, Instant now) {
        return new ContractOffer(contractNegotiationId, humanReadable, hash, next, createdDate, now);
    }
}
