package eu.simpl.offboarding.domain;

import java.net.InetAddress;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.security.web.util.matcher.IpAddressMatcher;

/** Checks of AD-25 before a call to a participant host: allowed suffix, no IP literal, no blocked address. */
public final class AddressPolicy {
  private static final Pattern HOST = Pattern.compile(
      "^(?=.{1,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)(\\.[a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?)+$");
  private static final Pattern IPV4 = Pattern.compile("^[0-9.]+$");

  private final List<String> allowedSuffixes;
  private final List<IpAddressMatcher> blocked;

  public AddressPolicy(List<String> allowedSuffixes, List<String> blockedRanges, List<String> ownRanges) {
    this.allowedSuffixes = allowedSuffixes.stream().map(s -> s.trim().toLowerCase(Locale.ROOT))
        .filter(s -> !s.isEmpty()).toList();
    this.blocked = java.util.stream.Stream.concat(blockedRanges.stream(), ownRanges.stream())
        .map(String::trim).filter(s -> !s.isEmpty()).map(AddressPolicy::matcher).toList();
  }

  private static IpAddressMatcher matcher(String range) {
    return new IpAddressMatcher(range);
  }

  /** True when the host name may be called at all (before resolution). */
  public boolean hostAllowed(String host) {
    if (host == null || allowedSuffixes.isEmpty()) {
      return false;
    }
    String h = host.toLowerCase(Locale.ROOT);
    if (h.contains(":") || IPV4.matcher(h).matches() || h.equals("localhost") || !HOST.matcher(h).matches()) {
      return false;
    }
    for (String suffix : allowedSuffixes) {
      String s = suffix.startsWith(".") ? suffix : "." + suffix;
      if (h.endsWith(s) && h.length() > s.length()) {
        return true;
      }
    }
    return false;
  }

  /** True when the resolved address is not loopback, link-local, private or the GA's own. */
  public boolean addressAllowed(InetAddress address) {
    if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
        || address.isMulticastAddress()) {
      return false;
    }
    String text = address.getHostAddress();
    int pct = text.indexOf('%');
    if (pct >= 0) {
      text = text.substring(0, pct);
    }
    for (IpAddressMatcher m : blocked) {
      if (m.matches(text)) {
        return false;
      }
    }
    return true;
  }
}
