package eu.simpl.offboarding.domain;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

/**
 * credentialId of a certificate (D119, O8 assumed): 'z' followed by the base58btc encoding (Bitcoin alphabet)
 * of the SHA-256 multihash (0x12 0x20 + digest) of the DER-encoded SubjectPublicKeyInfo. At most 48 characters.
 */
public final class CredentialIds {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);
    public static final int MAX_LENGTH = 64;

    private CredentialIds() {
    }

    public static String of(X509Certificate certificate) {
        return fromSubjectPublicKeyInfo(certificate.getPublicKey().getEncoded());
    }

    public static String fromSubjectPublicKeyInfo(byte[] spkiDer) {
        byte[] digest;
        try {
            digest = MessageDigest.getInstance("SHA-256").digest(spkiDer);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
        byte[] multihash = new byte[digest.length + 2];
        multihash[0] = 0x12;
        multihash[1] = 0x20;
        System.arraycopy(digest, 0, multihash, 2, digest.length);
        return "z" + base58(multihash);
    }

    /** Base58 (Bitcoin alphabet), leading zero bytes as '1'. */
    public static String base58(byte[] input) {
        StringBuilder out = new StringBuilder();
        BigInteger value = new BigInteger(1, input);
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(BASE);
            out.append(ALPHABET.charAt(qr[1].intValue()));
            value = qr[0];
        }
        for (int i = 0; i < input.length && input[i] == 0; i++) {
            out.append('1');
        }
        return out.reverse().toString();
    }

    /** A credentialId as published: at most 64 characters (M2). */
    public static boolean withinPublishedLimit(String credentialId) {
        return credentialId != null && !credentialId.isEmpty() && credentialId.length() <= MAX_LENGTH;
    }
}
