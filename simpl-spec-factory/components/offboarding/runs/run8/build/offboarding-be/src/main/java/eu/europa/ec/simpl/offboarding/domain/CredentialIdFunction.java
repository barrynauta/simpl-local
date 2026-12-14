package eu.europa.ec.simpl.offboarding.domain;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;

/**
 * credentialId of a certificate (D119, O8 assumed): 'z' plus base58btc of the SHA-256 multihash (0x12 0x20 and the
 * 32-byte digest) of the DER-encoded SubjectPublicKeyInfo.
 */
public final class CredentialIdFunction {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private CredentialIdFunction() {}

    public static String of(PublicKey key) {
        return ofSubjectPublicKeyInfo(key.getEncoded());
    }

    public static String ofSubjectPublicKeyInfo(byte[] spkiDer) {
        byte[] digest = sha256(spkiDer);
        byte[] multihash = new byte[digest.length + 2];
        multihash[0] = 0x12;
        multihash[1] = 0x20;
        System.arraycopy(digest, 0, multihash, 2, digest.length);
        return "z" + base58(multihash);
    }

    static String base58(byte[] input) {
        StringBuilder out = new StringBuilder();
        BigInteger value = new BigInteger(1, input);
        while (value.signum() > 0) {
            BigInteger[] division = value.divideAndRemainder(BASE);
            out.append(ALPHABET.charAt(division[1].intValue()));
            value = division[0];
        }
        for (int i = 0; i < input.length && input[i] == 0; i++) {
            out.append(ALPHABET.charAt(0));
        }
        return out.reverse().toString();
    }

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
