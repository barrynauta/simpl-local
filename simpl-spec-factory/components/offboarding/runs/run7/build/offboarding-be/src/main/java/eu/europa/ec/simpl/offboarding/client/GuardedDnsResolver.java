package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.AddressPolicy;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;

/**
 * Resolves an agent host once and refuses it when any address lies in a refused range; the connection then uses the
 * checked addresses (no second resolution, against DNS rebinding, AD-25).
 */
public class GuardedDnsResolver implements DnsResolver {
    private final AddressPolicy policy;
    private final DnsResolver system;

    public GuardedDnsResolver(AddressPolicy policy) {
        this(policy, SystemDefaultDnsResolver.INSTANCE);
    }

    GuardedDnsResolver(AddressPolicy policy, DnsResolver system) {
        this.policy = policy;
        this.system = system;
    }

    @Override
    public InetAddress[] resolve(String host) throws UnknownHostException {
        if (!policy.hostAllowed(host)) {
            throw new AgentClient.BlockedAddressException("host not allowed: " + host);
        }
        InetAddress[] addresses = system.resolve(host);
        for (InetAddress address : addresses) {
            if (!policy.addressAllowed(address)) {
                throw new AgentClient.BlockedAddressException("address refused for " + host);
            }
        }
        return addresses;
    }

    @Override
    public String resolveCanonicalHostname(String host) throws UnknownHostException {
        return host;
    }
}
