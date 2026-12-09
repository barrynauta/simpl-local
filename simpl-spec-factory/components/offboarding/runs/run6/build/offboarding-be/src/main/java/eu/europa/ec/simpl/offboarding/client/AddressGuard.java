package eu.europa.ec.simpl.offboarding.client;

import java.math.BigInteger;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Host name and address checks of AD-25 (OWASP-11): the tier2Fqdn must be a host name under an allowed suffix, and no
 * resolved address may be loopback, link-local, private or the governance authority's own.
 */
public class AddressGuard {
    private static final Pattern HOST = Pattern.compile(
            "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$");
    private final List<String> suffixes;
    private final List<String> blocked;

    public AddressGuard(List<String> suffixes, List<String> blockedRanges, List<String> ownRanges) {
        this.suffixes = suffixes.stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        this.blocked = new java.util.ArrayList<>(blockedRanges);
        this.blocked.addAll(ownRanges);
    }

    public boolean hostAllowed(String host) {
        if (host == null) {
            return false;
        }
        String h = host.toLowerCase(Locale.ROOT);
        if (!HOST.matcher(h).matches()) {
            return false;
        }
        return suffixes.stream().anyMatch(s -> h.endsWith(s.startsWith(".") ? s : "." + s));
    }

    /** Resolves the host; throws UnknownHostException when it does not resolve. */
    public boolean addressesAllowed(String host) throws UnknownHostException {
        InetAddress[] all = InetAddress.getAllByName(host);
        for (InetAddress a : all) {
            if (a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress() || a.isMulticastAddress()) {
                return false;
            }
            for (String range : blocked) {
                if (inRange(a, range)) {
                    return false;
                }
            }
        }
        return true;
    }

    static boolean inRange(InetAddress a, String cidr) {
        try {
            String[] parts = cidr.split("/");
            InetAddress net = InetAddress.getByName(parts[0]);
            if (net.getAddress().length != a.getAddress().length) {
                return false;
            }
            int bits = parts.length > 1 ? Integer.parseInt(parts[1]) : net.getAddress().length * 8;
            int total = net.getAddress().length * 8;
            BigInteger all = BigInteger.ONE.shiftLeft(total).subtract(BigInteger.ONE);
            BigInteger mask = all.xor(BigInteger.ONE.shiftLeft(total - bits).subtract(BigInteger.ONE));
            BigInteger x = new BigInteger(1, a.getAddress()).and(mask);
            BigInteger y = new BigInteger(1, net.getAddress()).and(mask);
            return x.equals(y);
        } catch (UnknownHostException | NumberFormatException e) {
            return false;
        }
    }
}
