package eu.europa.ec.simpl.iam.service;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.types.TypeManager;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OFFB-31, AD-26 (b): refuses a counterparty whose participant status is not ACTIVE.
 *
 * The status is read from the Identity Provider (I9, getParticipantStatus) through a configurable url template
 * ({id} is replaced by the participant id), cached per participant for a configurable time (default 300 s, the bound
 * of OB-R17) and read with a short time limit (default 2 s). A status that cannot be read is a refusal (fail closed for
 * this check only). Only a positive ACTIVE answer is cached. Disabled when no url is configured, so connectors without
 * the setting behave as before.
 *
 * Outgoing messages only carry the counterparty's protocol address (AudienceResolver of IamExtension). The address is
 * mapped to a participant id by a configured list, a stand-in for the agent addresses the Identity Provider records
 * (AD-19). An address that is not in the list is not checked on the way out; the receiving side still checks.
 */
public class MembershipGuard {

    public record Verdict(boolean allowed, String reason) {}

    private record Entry(String status, long readAtMillis) {}

    private final boolean enabled;
    private final String statusUrlTemplate;
    private final long cacheMillis;
    private final Map<String, String> participantByAddress;
    private final OkHttpClient client;
    private final TypeManager typeManager;
    private final Monitor monitor;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();

    public MembershipGuard(String statusUrlTemplate, long cacheSeconds, long timeoutMillis, String addressMap,
                           OkHttpClient client, TypeManager typeManager, Monitor monitor) {
        this.enabled = statusUrlTemplate != null && !statusUrlTemplate.isBlank();
        this.statusUrlTemplate = statusUrlTemplate;
        this.cacheMillis = cacheSeconds * 1000L;
        this.participantByAddress = parse(addressMap);
        this.client = client.newBuilder().callTimeout(Duration.ofMillis(timeoutMillis)).build();
        this.typeManager = typeManager;
        this.monitor = monitor;
    }

    public boolean enabled() {
        return enabled;
    }

    public String participantForAddress(String address) {
        return address == null ? null : participantByAddress.get(address.replaceAll("/+$", ""));
    }

    public Verdict check(String participantId) {
        if (!enabled) {
            return new Verdict(true, "membership check disabled");
        }
        if (participantId == null || participantId.isBlank()) {
            return new Verdict(false, "counterparty has no participant id");
        }
        var now = System.currentTimeMillis();
        var hit = cache.get(participantId);
        if (hit != null && now - hit.readAtMillis() < cacheMillis) {
            return new Verdict(true, "status ACTIVE (cached)");
        }
        String status;
        try {
            status = readStatus(participantId);
        } catch (Exception e) {
            monitor.warning("MembershipGuard: status of " + participantId + " could not be read: " + e.getMessage());
            return new Verdict(false, "participant status could not be read");
        }
        if ("ACTIVE".equals(status)) {
            cache.put(participantId, new Entry(status, now));
            return new Verdict(true, "status ACTIVE");
        }
        cache.remove(participantId);
        return new Verdict(false, "participant status " + status);
    }

    private String readStatus(String participantId) throws Exception {
        var url = statusUrlTemplate.replace("{id}", participantId);
        var request = new Request.Builder().get().url(url).build();
        try (var response = client.newCall(request).execute()) {
            if (response.code() == 404) {
                return "UNKNOWN";
            }
            if (!response.isSuccessful() || response.body() == null) {
                throw new IllegalStateException("HTTP " + response.code());
            }
            var node = typeManager.getMapper().readTree(response.body().string());
            var status = node.path("status");
            if (status.isObject()) {
                status = status.path("value");
            }
            if (status.isMissingNode() || status.isNull()) {
                throw new IllegalStateException("answer has no status");
            }
            return status.asText();
        }
    }

    private static Map<String, String> parse(String addressMap) {
        var out = new HashMap<String, String>();
        if (addressMap == null) {
            return out;
        }
        for (var pair : addressMap.split(",")) {
            var i = pair.lastIndexOf('=');
            if (i > 0) {
                out.put(pair.substring(0, i).trim().replaceAll("/+$", ""), pair.substring(i + 1).trim());
            }
        }
        return out;
    }
}
