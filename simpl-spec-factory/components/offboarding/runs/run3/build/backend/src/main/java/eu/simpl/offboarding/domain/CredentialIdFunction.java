package eu.simpl.offboarding.domain;

import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * credentialId of a certificate (D119, O8): 'z' plus the base58btc (Bitcoin alphabet) encoding of the SHA-256
 * multihash (0x12 0x20 followed by the digest) of the DER-encoded SubjectPublicKeyInfo.
 */
public final class CredentialIdFunction {
    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private CredentialIdFunction() {
    }

    public static String of(byte[] subjectPublicKeyInfoDer) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(subjectPublicKeyInfoDer);
            byte[] multihash = ByteBuffer.allocate(34).put((byte) 0x12).put((byte) 0x20).put(digest).array();
            return "z" + base58(multihash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    static String base58(byte[] input) {
        StringBuilder sb = new StringBuilder();
        BigInteger value = new BigInteger(1, input);
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            value = qr[0];
        }
        for (int i = 0; i < input.length && input[i] == 0; i++) {
            sb.append('1');
        }
        return sb.reverse().toString();
    }
}
