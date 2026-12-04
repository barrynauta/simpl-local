package eu.simpl.onboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.domain.Enums.TimeUnit;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/** D11, D12, D15, D18, D22. */
class ChecksTest {

    private static String base58(byte[] bytes) {
        String alphabet = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
        BigInteger n = new BigInteger(1, bytes);
        StringBuilder sb = new StringBuilder();
        while (n.signum() > 0) {
            BigInteger[] qr = n.divideAndRemainder(BigInteger.valueOf(58));
            sb.append(alphabet.charAt(qr[1].intValue()));
            n = qr[0];
        }
        for (byte b : bytes) {
            if (b != 0) {
                break;
            }
            sb.append('1');
        }
        return sb.reverse().toString();
    }

    @Test
    void credentialIdIs48BytesOfBase58() {
        byte[] digest = new byte[48];
        digest[0] = 7;
        digest[47] = 9;
        assertThat(Checks.isCredentialId(base58(digest))).isTrue();
        assertThat(Checks.isCredentialId(base58(new byte[] {1, 2, 3}))).isFalse();
        assertThat(Checks.isCredentialId("0OIl")).isFalse();
        assertThat(Checks.isCredentialId("")).isFalse();
    }

    @Test
    void base58KeepsLeadingZeros() {
        assertThat(Checks.base58Decode("11")).hasValueSatisfying(b -> assertThat(b).containsExactly(0, 0));
    }

    @Test
    void signatures() {
        assertThat(Checks.signatureMatches("application/pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII))).isTrue();
        assertThat(Checks.signatureMatches("APPLICATION/PDF", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII))).isTrue();
        assertThat(Checks.signatureMatches("application/pdf", "hello".getBytes(StandardCharsets.US_ASCII))).isFalse();
        assertThat(Checks.signatureMatches("application/pdf", new byte[] {'%'})).isFalse();
        assertThat(Checks.signatureMatches("image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0})).isTrue();
        assertThat(Checks.signatureMatches("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isTrue();
        assertThat(Checks.signatureMatches("image/jpeg", new byte[] {1, 2, 3})).isFalse();
        assertThat(Checks.signatureMatches("text/plain", new byte[] {1})).isTrue();
        assertThat(Checks.signatureMatches(null, new byte[] {1})).isTrue();
    }

    @Test
    void expiryUsesTheHourLength() {
        Instant t = Instant.parse("2026-01-01T00:00:00Z");
        assertThat(Checks.expiryInstant(t, 2, TimeUnit.DAY, Duration.ofHours(1))).isEqualTo(t.plus(Duration.ofHours(48)));
        assertThat(Checks.expiryInstant(t, 3, TimeUnit.HOUR, Duration.ofSeconds(1))).isEqualTo(t.plusSeconds(3));
    }

    @Test
    void validationUriAllowList() {
        List<String> hosts = List.of("validator.example");
        assertThat(Checks.validationUriAllowed("https://validator.example/check", hosts)).isTrue();
        assertThat(Checks.validationUriAllowed("https://VALIDATOR.example/check", hosts)).isTrue();
        assertThat(Checks.validationUriAllowed("http://validator.example/check", hosts)).isFalse();
        assertThat(Checks.validationUriAllowed("https://user@validator.example/check", hosts)).isFalse();
        assertThat(Checks.validationUriAllowed("https://other.example/check", hosts)).isFalse();
        assertThat(Checks.validationUriAllowed("https://validator.example/check", List.of())).isFalse();
        assertThat(Checks.validationUriAllowed("not a uri", hosts)).isFalse();
        assertThat(Checks.validationUriAllowed(null, hosts)).isFalse();
    }

    @Test
    void organisationKeyIgnoresCaseAndSpaces() {
        assertThat(Checks.organisationKey("  Acme BV ")).isEqualTo(Checks.organisationKey("acme bv"));
    }
}
