package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.domain.HostPolicy.Cidr;
import java.net.InetAddress;
import java.util.List;
import org.junit.jupiter.api.Test;

class HostPolicyTest {

    private static InetAddress ip(String text) throws Exception {
        return InetAddress.getByName(text);
    }

    private final HostPolicy policy = new HostPolicy(List.of(".example", "Corp.test ", " "), List.of("10.0.0.0/8", "192.168.1.0/24", "", " fc00::/7"));

    @Test
    void hostSuffixes() {
        assertThat(policy.hostAllowed("agent.example")).isTrue();
        assertThat(policy.hostAllowed("AGENT.Example")).isTrue();
        assertThat(policy.hostAllowed("a.b.corp.test")).isTrue();
        assertThat(policy.hostAllowed("example")).isFalse();
        assertThat(policy.hostAllowed("agent.example.org")).isFalse();
        assertThat(policy.hostAllowed("agentexample")).isFalse();
        assertThat(policy.hostAllowed("evilcorp.test")).isFalse();
    }

    @Test
    void rejectsLiteralsAndLocalhost() {
        assertThat(policy.hostAllowed(null)).isFalse();
        assertThat(policy.hostAllowed("localhost")).isFalse();
        assertThat(policy.hostAllowed("a.localhost")).isFalse();
        assertThat(policy.hostAllowed("127.0.0.1")).isFalse();
        assertThat(policy.hostAllowed("[::1]")).isFalse();
        assertThat(policy.hostAllowed("a.example:8080")).isFalse();
        assertThat(new HostPolicy(List.of(".0"), List.of()).hostAllowed("1.2.3.0")).isFalse();
    }

    @Test
    void rejectsBadSyntax() {
        assertThat(policy.hostAllowed("-a.example")).isFalse();
        assertThat(policy.hostAllowed("a-.example")).isFalse();
        assertThat(policy.hostAllowed("a..example")).isFalse();
        assertThat(policy.hostAllowed("a b.example")).isFalse();
        assertThat(policy.hostAllowed("a_b.example")).isFalse();
        assertThat(policy.hostAllowed("")).isFalse();
        assertThat(policy.hostAllowed("a".repeat(64) + ".example")).isFalse();
        assertThat(policy.hostAllowed("a".repeat(63) + ".example")).isTrue();
        assertThat(policy.hostAllowed(("a".repeat(60) + ".").repeat(5) + "example")).isFalse();
        assertThat(policy.hostAllowed("a-b.example")).isTrue();
        assertThat(policy.hostAllowed("a1.example")).isTrue();
    }

    @Test
    void addresses() throws Exception {
        assertThat(policy.addressesAllowed(null)).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[0])).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("93.184.216.34")})).isTrue();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("93.184.216.34"), ip("10.1.2.3")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("127.0.0.1")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("0.0.0.0")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("169.254.1.1")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("224.0.0.1")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("192.168.1.9")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("192.168.2.9")})).isTrue();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("fd00::1")})).isFalse();
        assertThat(policy.addressesAllowed(new InetAddress[] {ip("2606:4700::1")})).isTrue();
    }

    @Test
    void cidrContains() throws Exception {
        Cidr c = Cidr.parse("172.16.0.0/12");
        assertThat(c.contains(ip("172.16.0.1"))).isTrue();
        assertThat(c.contains(ip("172.31.255.255"))).isTrue();
        assertThat(c.contains(ip("172.32.0.0"))).isFalse();
        assertThat(c.contains(ip("172.15.255.255"))).isFalse();
        assertThat(c.contains(ip("fc00::1"))).isFalse();
        Cidr host = Cidr.parse("1.2.3.4");
        assertThat(host.prefix()).isEqualTo(32);
        assertThat(host.contains(ip("1.2.3.4"))).isTrue();
        assertThat(host.contains(ip("1.2.3.5"))).isFalse();
        Cidr all = Cidr.parse("0.0.0.0/0");
        assertThat(all.contains(ip("8.8.8.8"))).isTrue();
        Cidr v6 = Cidr.parse("fe80::/10");
        assertThat(v6.contains(ip("fe80::1"))).isTrue();
        assertThat(v6.contains(ip("fec0::1"))).isFalse();
        assertThat(Cidr.parse("::1").prefix()).isEqualTo(128);
        assertThat(Cidr.parse("10.0.0.0/9").contains(ip("10.128.0.1"))).isFalse();
        assertThat(Cidr.parse("10.0.0.0/9").contains(ip("10.127.0.1"))).isTrue();
    }

    @Test
    void cidrParseErrors() {
        assertThatThrownBy(() -> Cidr.parse("example.com/8")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Cidr.parse("10.0.0.0/33")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Cidr.parse("10.0.0.0/-1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Cidr.parse("10.0.0.0/x")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Cidr.parse("999.1.1.1")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HostPolicy(List.of(), List.of("bad"))).isInstanceOf(IllegalArgumentException.class);
        assertThat(Cidr.parse("10.0.0.0/32").prefix()).isEqualTo(32);
        assertThat(Cidr.parse("::/0").prefix()).isZero();
    }
}
