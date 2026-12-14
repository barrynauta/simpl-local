package eu.europa.ec.simpl.offboarding.domain;

import java.math.BigInteger;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;

/**
 * Checks a participant host before it is called (AD-25, M16, OWASP-11): the host name must be under an allowed
 * suffix and not an address literal, and none of its addresses may lie in a blocked or own range.
 */
public final class AddressGuard {

    private record Range(BigInteger start, BigInteger end, int length) {
        boolean contains(InetAddress address) {
            byte[] bytes = address.getAddress();
            if (bytes.length != length) {
                return false;
            }
            BigInteger value = new BigInteger(1, bytes);
            return value.compareTo(start) >= 0 && value.compareTo(end) <= 0;
        }
    }

    private final List<String> allowedSuffixes;
    private final List<Range> blocked;

    public AddressGuard(List<String> allowedSuffixes, List<String> blockedRanges) {
        if (allowedSuffixes == null || allowedSuffixes.isEmpty()) {
            throw new IllegalArgumentException("The list of allowed agent suffixes must not be empty");
        }
        this.allowedSuffixes = allowedSuffixes.stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .toList();
        this.blocked = blockedRanges.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(AddressGuard::parse)
                .toList();
    }

    /** True when the host name is acceptable as an agent name. */
    public boolean hostAllowed(String host) {
        if (host == null || host.isBlank() || host.contains(":") || host.length() > 253) {
            return false;
        }
        String lower = host.toLowerCase(Locale.ROOT);
        if (lower.matches("[0-9.]+") || "localhost".equals(lower)) {
            return false;
        }
        return lower.matches("[a-z0-9]([a-z0-9-]{0,62}[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]{0,62}[a-z0-9])?)*")
                && allowedSuffixes.stream().anyMatch(lower::endsWith);
    }

    /** True when the address lies in no blocked range. */
    public boolean addressAllowed(InetAddress address) {
        return blocked.stream().noneMatch(range -> range.contains(address));
    }

    static Range parse(String cidr) {
        String[] parts = cidr.split("/");
        try {
            byte[] base = InetAddress.getByName(parts[0]).getAddress();
            int bits = base.length * 8;
            int prefix = parts.length > 1 ? Integer.parseInt(parts[1]) : bits;
            BigInteger value = new BigInteger(1, base);
            BigInteger hostMask = BigInteger.ONE.shiftLeft(bits - prefix).subtract(BigInteger.ONE);
            BigInteger start = value.andNot(hostMask);
            return new Range(start, start.or(hostMask), base.length);
        } catch (UnknownHostException | NumberFormatException e) {
            throw new IllegalArgumentException("Not an address range: " + cidr, e);
        }
    }
}
