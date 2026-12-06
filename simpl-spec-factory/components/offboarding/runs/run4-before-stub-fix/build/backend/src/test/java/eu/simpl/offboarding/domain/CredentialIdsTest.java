package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class CredentialIdsTest {

    @Test
    void base58KnownVectors() {
        assertThat(CredentialIds.base58(new byte[0])).isEmpty();
        assertThat(CredentialIds.base58("Hello World!".getBytes(StandardCharsets.UTF_8))).isEqualTo("2NEpo7TZRRrLZSi2U");
        assertThat(CredentialIds.base58(new byte[] {0, 0, 1})).isEqualTo("112");
        assertThat(CredentialIds.base58(new byte[] {0})).isEqualTo("1");
        assertThat(CredentialIds.base58(new byte[] {57})).isEqualTo("z");
        assertThat(CredentialIds.base58(new byte[] {58})).isEqualTo("21");
        assertThat(CredentialIds.base58(new byte[] {0x61})).isEqualTo("2g");
        assertThat(CredentialIds.base58(new byte[] {(byte) 0xff, (byte) 0xff})).isEqualTo("LUv");
    }

    @Test
    void publicKeyIdHasMultihashShape() throws Exception {
        byte[] spki = "some key bytes".getBytes(StandardCharsets.UTF_8);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(spki);
        byte[] multihash = new byte[34];
        multihash[0] = 0x12;
        multihash[1] = 0x20;
        System.arraycopy(digest, 0, multihash, 2, 32);
        String id = CredentialIds.ofPublicKey(spki);
        assertThat(id).isEqualTo("z" + CredentialIds.base58(multihash));
        assertThat(id).startsWith("zQm");
        assertThat(id).hasSize(47);
        assertThat(CredentialIds.ofPublicKey(spki)).isEqualTo(id);
        assertThat(CredentialIds.ofPublicKey("other".getBytes(StandardCharsets.UTF_8))).isNotEqualTo(id);
    }

    @Test
    void certificateUsesPublicKeyEncoding() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var keys = generator.generateKeyPair();
        X509Certificate certificate = Mockito.mock(X509Certificate.class);
        Mockito.when(certificate.getPublicKey()).thenReturn(keys.getPublic());
        assertThat(CredentialIds.of(certificate)).isEqualTo(CredentialIds.ofPublicKey(keys.getPublic().getEncoded()));
    }
}
