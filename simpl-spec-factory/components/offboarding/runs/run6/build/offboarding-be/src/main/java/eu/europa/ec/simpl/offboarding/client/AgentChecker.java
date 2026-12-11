package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.CheckEvaluator.AgentCounts;
import eu.europa.ec.simpl.offboarding.domain.CredentialIdFunction;
import java.net.URI;
import java.net.UnknownHostException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import tools.jackson.databind.JsonNode;

/**
 * The contract check on one agent (I10, OFFB-5, OFFB-7): host and address checks, circuit breaker, mTLS with the
 * governance authority's credential, no Authorization header, binding of the server certificate to a credential of
 * the participant (AD-25, D119, D135). Any answer other than 200 with a valid body gives null (NOT_POSSIBLE).
 */
public class AgentChecker {
    private static final Logger LOG = LogManager.getLogger(AgentChecker.class);
    private final HttpCaller http;
    private final AddressGuard guard;
    private final CircuitBreakers breakers;
    private final int port;

    public AgentChecker(HttpCaller http, AddressGuard guard, CircuitBreakers breakers, int port) {
        this.http = http;
        this.guard = guard;
        this.breakers = breakers;
        this.port = port;
    }

    public AgentCounts check(String host, Set<String> credentialIds, CallContext ctx) {
        if (!guard.hostAllowed(host)) {
            LOG.warn("agent {} not under an allowed suffix", host);
            return null;
        }
        if (breakers.isOpen(host)) {
            LOG.warn("circuit breaker open for agent {}", host);
            return null;
        }
        try {
            if (!guard.addressesAllowed(host)) {
                LOG.warn("agent {} resolves to a blocked address", host);
                return null;
            }
        } catch (UnknownHostException e) {
            LOG.debug("agent {} does not resolve yet; the call is tried and retried", host);
        }
        URI uri =
                URI.create("https://" + host + (port == 443 ? "" : ":" + port) + "/contract/v1/activeContractSummary");
        HttpCaller.Response r;
        try {
            r = http.call("GET", uri, Map.of("Accept", "application/json"), null, ctx, true);
        } catch (CallFailure f) {
            if (f.kind() != CallFailure.Kind.DEADLINE && f.kind() != CallFailure.Kind.OTHER) {
                breakers.failure(host);
            }
            LOG.warn("agent {} call failed: {}", host, f.kind());
            return null;
        }
        if (r.status() >= 500) {
            breakers.failure(host);
            return null;
        }
        if (r.status() != 200) {
            return null;
        }
        breakers.success(host);
        if (!bound(r.peer(), credentialIds)) {
            LOG.warn("agent {} presented a certificate that is not a credential of the participant", host);
            return null;
        }
        return parse(r.body());
    }

    static boolean bound(Certificate[] peer, Set<String> credentialIds) {
        if (peer == null || peer.length == 0 || !(peer[0] instanceof X509Certificate leaf)) {
            return false;
        }
        return credentialIds.contains(CredentialIdFunction.of(leaf));
    }

    static AgentCounts parse(String body) {
        try {
            JsonNode n = HttpCallerJson.JSON.readTree(body);
            if (!n.isObject() || n.size() != 3) {
                return null;
            }
            JsonNode a = n.get("agreements");
            JsonNode g = n.get("negotiations");
            JsonNode c = n.get("countedAt");
            if (a == null
                    || g == null
                    || c == null
                    || !a.isIntegralNumber()
                    || !g.isIntegralNumber()
                    || !c.isString()) {
                return null;
            }
            if (a.asLong() < 0 || g.asLong() < 0 || a.asLong() > Integer.MAX_VALUE || g.asLong() > Integer.MAX_VALUE) {
                return null;
            }
            OffsetDateTime.parse(c.asString());
            return new AgentCounts(a.asInt(), g.asInt());
        } catch (RuntimeException e) {
            return null;
        }
    }

    static final class HttpCallerJson {
        static final tools.jackson.databind.json.JsonMapper JSON =
                tools.jackson.databind.json.JsonMapper.builder().build();

        private HttpCallerJson() {}
    }
}
