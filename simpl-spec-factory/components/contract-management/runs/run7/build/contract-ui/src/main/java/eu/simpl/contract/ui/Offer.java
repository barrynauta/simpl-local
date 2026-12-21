package eu.simpl.contract.ui;

import eu.simpl.contract.common.text.Times;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** The UI backend's stored presentation of the usage contract offer (D3, D9). */
public record Offer(
        String contractNegotiationId,
        String humanReadable,
        String hash,
        Status status,
        long version,
        Instant createdDate,
        Instant lastUpdatedDate) {

    /** The UI backend copy of the offer status (D5): TERMINATED means timed out. */
    public enum Status {
        CREATED,
        ACCEPTED,
        REJECTED,
        TERMINATED
    }

    public Map<String, Object> view() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("contractNegotiationId", contractNegotiationId);
        m.put("humanReadable", humanReadable);
        m.put("hash", hash);
        m.put("status", status.name());
        m.put("createdDate", Times.format(createdDate));
        m.put("lastUpdatedDate", Times.format(lastUpdatedDate));
        return m;
    }
}
