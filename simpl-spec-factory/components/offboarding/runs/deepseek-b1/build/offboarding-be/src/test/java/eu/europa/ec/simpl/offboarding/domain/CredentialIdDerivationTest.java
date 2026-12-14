package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.security.PublicKey;
import java.security.cert.X509Certificate;
import org.junit.jupiter.api.Test;

class CredentialIdDerivationTest {

    private static final String BASE58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";

    private static X509Certificate certWithSpki(byte[] spki) {
        PublicKey key = mock(PublicKey.class);
        when(key.getEncoded()).thenReturn(spki);
        X509Certificate cert = mock(X509Certificate.class);
        when(cert.getPublicKey()).thenReturn(key);
        return cert;
    }

    @Test
    void derivesTheZPrefixedBase58btcMultihashOfTheSpki() {
        String id = CredentialIdDerivation.derive(certWithSpki(new byte[] {1, 2, 3, 4}));
        assertThat(id).startsWith("z");
        assertThat(id.length()).isLessThanOrEqualTo(48);
        for (char c : id.substring(1).toCharArray()) {
            assertThat(BASE58.indexOf(c)).isGreaterThanOrEqualTo(0);
        }
    }

    @Test
    void isDeterministicForTheSameCertificate() {
        byte[] spki = new byte[] {9, 8, 7, 6, 5};
        assertThat(CredentialIdDerivation.derive(certWithSpki(spki)))
                .isEqualTo(CredentialIdDerivation.derive(certWithSpki(spki)));
    }

    @Test
    void differsAcrossDifferentKeys() {
        String a = CredentialIdDerivation.derive(certWithSpki(new byte[] {1, 1, 1}));
        String b = CredentialIdDerivation.derive(certWithSpki(new byte[] {2, 2, 2}));
        assertThat(a).isNotEqualTo(b);
    }

    @Test
    void staysWithinThePublishedMaximumLengthForLargeKeys() {
        byte[] spki = new byte[512];
        for (int i = 0; i < spki.length; i++) {
            spki[i] = (byte) i;
        }
        assertThat(CredentialIdDerivation.derive(certWithSpki(spki)).length()).isLessThanOrEqualTo(48);
    }
}
