package eu.simpl.offboarding.domain;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Checks of an agent host before any call (AD-25, M16, OWASP-11): the host name must be under an allowed
 * suffix and not an IP literal or localhost; every resolved address must lie outside the blocked ranges
 * (loopback, link-local, private) and the governance authority's own ranges.
 */
public final class HostPolicy {

    private static final Pattern HOST = Pattern.compile("^(?=.{1,253}$)([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)(\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+$");
    private static final Pattern IPV4 = Pattern.compile("^[0-9.]+$");

    private final List<String> allowedSuffixes;
    private final List<Cidr> blocked;

    public HostPolicy(List<String> allowedSuffixes, List<String> blockedRanges) {
        this.allowedSuffixes = allowedSuffixes.stream().map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList();
        List<Cidr> ranges = new ArrayList<>();
        for (String range : blockedRanges) {
            if (!range.isBlank()) {
                ranges.add(Cidr.parse(range.trim()));
            }
        }
        this.blocked = List.copyOf(ranges);
    }

    /** True when the host name may be called. */
    public boolean hostAllowed(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        if (h.equals("localhost") || h.endsWith(".localhost") || IPV4.matcher(h).matches() || h.contains(":")) {
            return false;
        }
        if (!HOST.matcher(h).matches()) {
            return false;
        }
        return allowedSuffixes.stream().anyMatch(s -> h.endsWith(s.startsWith(".") ? s : "." + s));
    }

    /** True when every address is outside the blocked ranges (and there is at least one). */
    public boolean addressesAllowed(InetAddress[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return false;
        }
        for (InetAddress address : addresses) {
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                    || address.isMulticastAddress()) {
                return false;
            }
            for (Cidr range : blocked) {
                if (range.contains(address)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** An IPv4 or IPv6 address range. */
    public record Cidr(byte[] network, int prefix) {

        /** Parses an IP literal only; a name never goes to DNS here. */
        static InetAddress literal(String text) throws java.net.UnknownHostException {
            if (!text.matches("[0-9.]+|[0-9A-Fa-f:.]*:[0-9A-Fa-f:.]*")) {
                throw new IllegalArgumentException("Not an IP literal: " + text);
            }
            return InetAddress.getByName(text);
        }

        public static Cidr parse(String text) {
            String[] parts = text.split("/", 2);
            try {
                byte[] address = literal(parts[0]).getAddress();
                int prefix = parts.length == 2 ? Integer.parseInt(parts[1]) : address.length * 8;
                if (prefix < 0 || prefix > address.length * 8) {
                    throw new IllegalArgumentException("Bad prefix in " + text);
                }
                return new Cidr(address, prefix);
            } catch (RuntimeException | java.net.UnknownHostException e) {
                throw new IllegalArgumentException("Not an address range: " + text, e);
            }
        }

        public boolean contains(InetAddress address) {
            byte[] bytes = address.getAddress();
            if (bytes.length != network.length) {
                return false;
            }
            int full = prefix / 8;
            for (int i = 0; i < full; i++) {
                if (bytes[i] != network[i]) {
                    return false;
                }
            }
            int rest = prefix % 8;
            if (rest == 0) {
                return true;
            }
            int mask = (0xFF << (8 - rest)) & 0xFF;
            return (bytes[full] & mask) == (network[full] & mask);
        }
    }
}
