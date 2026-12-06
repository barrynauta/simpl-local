package eu.simpl.offboarding.domain;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Checks of an agent host before a call (AD-25, OWASP-11): the host name must be under an allowed suffix and not an
 * IP literal; every resolved address must lie outside the blocked and the governance authority's own ranges.
 */
public final class AddressPolicy {
    private static final Pattern HOST = Pattern.compile(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$");
    private static final Pattern IPV4 = Pattern.compile("^[0-9.]+$");

    private final List<String> suffixes;
    private final List<Cidr> blocked;

    public AddressPolicy(List<String> suffixes, List<String> blockedRanges) {
        this.suffixes = suffixes.stream().map(s -> s.trim().toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList();
        List<Cidr> list = new ArrayList<>();
        for (String r : blockedRanges) {
            if (!r.isBlank()) {
                list.add(Cidr.parse(r.trim()));
            }
        }
        this.blocked = list;
    }

    /** True when the host name may be called at all (suffix list, syntax, not an IP literal). */
    public boolean hostAllowed(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        if (!HOST.matcher(h).matches() || IPV4.matcher(h).matches() || "localhost".equals(h)) {
            return false;
        }
        return suffixes.stream().anyMatch(s -> h.endsWith(s.startsWith(".") ? s : "." + s));
    }

    /** True when the address is not in a blocked range. */
    public boolean addressAllowed(InetAddress address) {
        if (address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isAnyLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        return blocked.stream().noneMatch(c -> c.contains(address));
    }

    /** A CIDR range, IPv4 or IPv6. */
    public record Cidr(byte[] network, int prefix) {
        public static Cidr parse(String text) {
            try {
                String[] parts = text.split("/");
                byte[] net = InetAddress.getByName(parts[0]).getAddress();
                int prefix = parts.length > 1 ? Integer.parseInt(parts[1]) : net.length * 8;
                return new Cidr(net, prefix);
            } catch (Exception e) {
                throw new IllegalArgumentException("Invalid address range: " + text, e);
            }
        }

        public boolean contains(InetAddress address) {
            byte[] a = address.getAddress();
            if (a.length != network.length) {
                return false;
            }
            int full = prefix / 8;
            for (int i = 0; i < full; i++) {
                if (a[i] != network[i]) {
                    return false;
                }
            }
            int rest = prefix % 8;
            if (rest == 0) {
                return true;
            }
            int mask = (0xFF << (8 - rest)) & 0xFF;
            return (a[full] & mask) == (network[full] & mask);
        }
    }
}
