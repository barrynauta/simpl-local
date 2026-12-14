package eu.europa.ec.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import org.junit.jupiter.api.Test;

class AddressCheckerTest {

    private final AddressChecker checker = new AddressChecker();

    @Test
    void rejectsLoopbackAddresses() throws Exception {
        assertThat(checker.isAllowed(InetAddress.getByName("127.0.0.1"))).isFalse();
        assertThat(checker.isAllowed(InetAddress.getByName("::1"))).isFalse();
    }

    @Test
    void rejectsLinkLocalAddresses() throws Exception {
        assertThat(checker.isAllowed(InetAddress.getByName("169.254.1.1"))).isFalse();
    }

    @Test
    void rejectsSiteLocalAddresses() throws Exception {
        assertThat(checker.isAllowed(InetAddress.getByName("10.0.0.1"))).isFalse();
        assertThat(checker.isAllowed(InetAddress.getByName("172.16.0.1"))).isFalse();
        assertThat(checker.isAllowed(InetAddress.getByName("192.168.0.1"))).isFalse();
    }

    @Test
    void rejectsIpv6UniqueLocalAddresses() throws Exception {
        assertThat(checker.isAllowed(InetAddress.getByName("fd00::1"))).isFalse();
        assertThat(checker.isAllowed(InetAddress.getByName("fc00::1"))).isFalse();
    }

    @Test
    void allowsPublicAddresses() throws Exception {
        assertThat(checker.isAllowed(InetAddress.getByName("8.8.8.8"))).isTrue();
        assertThat(checker.isAllowed(InetAddress.getByName("2606:4700:4700::1111")))
                .isTrue();
    }
}
