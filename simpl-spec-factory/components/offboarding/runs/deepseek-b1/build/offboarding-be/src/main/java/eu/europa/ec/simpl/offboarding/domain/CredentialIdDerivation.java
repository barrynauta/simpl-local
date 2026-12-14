package eu.europa.ec.simpl.offboarding.domain;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

/**
 * Derives the credentialId of an agent's server certificate (D119): the letter 'z' followed by the
 * base58btc encoding (Bitcoin alphabet) of the SHA-256 multihash of the certificate's DER-encoded
 * SubjectPublicKeyInfo (the bytes 0x12 0x20 followed by the 32-byte digest). At most 48 characters.
 */
public final class CredentialIdDerivation {

    private static final char[] ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz".toCharArray();

    private CredentialIdDerivation() {}

    public static String derive(X509Certificate certificate) {
        byte[] der = certificate.getPublicKey().getEncoded();
        byte[] digest = sha256(der);
        byte[] multihash = new byte[2 + digest.length];
        multihash[0] = 0x12; // sha2-256
        multihash[1] = 0x20; // 32 bytes
        System.arraycopy(digest, 0, multihash, 2, digest.length);
        return "z" + base58btc(multihash);
    }

    private static byte[] sha256(byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String base58btc(byte[] input) {
        int zeroes = 0;
        while (zeroes < input.length && input[zeroes] == 0) {
            zeroes++;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < zeroes; i++) {
            sb.append('1');
        }
        int size = (input.length - zeroes) * 138 / 100 + 1;
        byte[] encoded = new byte[size];
        int encodedLength = 0;
        for (int i = zeroes; i < input.length; i++) {
            int carry = input[i] & 0xff;
            int j = 0;
            for (int k = size - 1; (carry != 0 || j < encodedLength) && k >= 0; k--, j++) {
                carry += (encoded[k] & 0xff) * 256;
                encoded[k] = (byte) (carry % 58);
                carry /= 58;
            }
            encodedLength = j;
        }
        for (int i = size - encodedLength; i < size; i++) {
            sb.append(ALPHABET[encoded[i] & 0xff]);
        }
        return sb.toString();
    }
}
