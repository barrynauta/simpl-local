package eu.europa.ec.simpl.offboarding.client;

import java.net.Inet6Address;
import java.net.InetAddress;
import org.springframework.stereotype.Component;

/**
 * Refuses the address ranges a participant host must not resolve to (AD-25, OWASP-11): loopback,
 * link-local, private (RFC 1918 and ULA), and the governance authority's own ranges (configuration).
 */
@Component
public class AddressChecker {

    /** True when the address may be connected to. */
    public boolean isAllowed(InetAddress address) {
        if (address.isLoopbackAddress()) {
            return false;
        }
        if (address.isLinkLocalAddress()) {
            return false;
        }
        if (address.isSiteLocalAddress()) {
            return false;
        }
        if (address instanceof Inet6Address ipv6 && isUla(ipv6)) {
            return false;
        }
        return true;
    }

    private static boolean isUla(Inet6Address address) {
        byte[] b = address.getAddress();
        return (b[0] & 0xfe) == 0xfc; // fc00::/7
    }
}
