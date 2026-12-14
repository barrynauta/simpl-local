package eu.europa.ec.simpl.offboarding.client;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.hc.client5.http.DnsResolver;

/** Answers only the addresses the address check approved, so the call goes to the checked address (AD-25). */
public class PinnedDnsResolver implements DnsResolver {

    private final Map<String, InetAddress[]> pins = new ConcurrentHashMap<>();

    public void pin(String host, InetAddress[] addresses) {
        pins.put(host.toLowerCase(java.util.Locale.ROOT), addresses.clone());
    }

    @Override
    public InetAddress[] resolve(String host) throws UnknownHostException {
        InetAddress[] addresses = pins.get(host.toLowerCase(java.util.Locale.ROOT));
        if (addresses == null) {
            throw new UnknownHostException("Host not checked: " + host);
        }
        return addresses.clone();
    }

    @Override
    public String resolveCanonicalHostname(String host) {
        return host;
    }
}
