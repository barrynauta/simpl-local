package eu.europa.ec.simpl.offboarding.domain;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The outbound address check of AD-25: allowed host suffixes, and refused address ranges (loopback, link-local,
 * private and the governance authority's own ranges). Fails closed: an empty suffix list allows nothing.
 */
public final class AddressPolicy {
    private final List<String> allowedSuffixes;
    private final List<Cidr> blocked;

    public AddressPolicy(List<String> allowedSuffixes, List<String> blockedRanges) {
        this.allowedSuffixes = allowedSuffixes.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> s.toLowerCase(Locale.ROOT))
                .toList();
        List<Cidr> ranges = new ArrayList<>();
        for (String range : blockedRanges) {
            if (!range.isBlank()) {
                ranges.add(Cidr.parse(range.trim()));
            }
        }
        this.blocked = List.copyOf(ranges);
    }

    /** True when the host is a name (not an IP literal, not localhost) under an allowed suffix. */
    public boolean hostAllowed(String host) {
        if (host == null || host.isBlank() || host.length() > 253) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        if (h.equals("localhost") || h.contains(":") || h.matches("[0-9.]+") || !h.matches("[a-z0-9.-]+")) {
            return false;
        }
        return allowedSuffixes.stream().anyMatch(s -> h.endsWith(s) && h.length() > s.length());
    }

    /** True when the address lies in no refused range. */
    public boolean addressAllowed(InetAddress address) {
        if (address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isAnyLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }
        return blocked.stream().noneMatch(c -> c.contains(address));
    }

    /** A CIDR range of IPv4 or IPv6 addresses. */
    record Cidr(byte[] network, int prefix) {
        static Cidr parse(String text) {
            String[] parts = text.split("/");
            try {
                byte[] address = InetAddress.getByName(parts[0]).getAddress();
                int prefix = parts.length > 1 ? Integer.parseInt(parts[1]) : address.length * 8;
                return new Cidr(address, prefix);
            } catch (UnknownHostException | NumberFormatException e) {
                throw new IllegalArgumentException("invalid address range " + text, e);
            }
        }

        boolean contains(InetAddress address) {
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
