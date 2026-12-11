package eu.europa.ec.simpl.offboarding.domain;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

/**
 * credentialId of a certificate (D119, O8 assumed): 'z' + base58btc (Bitcoin alphabet) of the SHA-256 multihash
 * (0x12 0x20 + digest) of the DER SubjectPublicKeyInfo.
 */
public final class CredentialIdFunction {
    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private CredentialIdFunction() {}

    public static String of(X509Certificate certificate) {
        return ofPublicKeyInfo(certificate.getPublicKey().getEncoded());
    }

    public static String ofPublicKeyInfo(byte[] spki) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(spki);
            byte[] multihash = new byte[digest.length + 2];
            multihash[0] = 0x12;
            multihash[1] = 0x20;
            System.arraycopy(digest, 0, multihash, 2, digest.length);
            return "z" + base58(multihash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static String base58(byte[] input) {
        BigInteger value = new BigInteger(1, input);
        StringBuilder sb = new StringBuilder();
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            value = qr[0];
        }
        for (byte b : input) {
            if (b != 0) {
                break;
            }
            sb.append('1');
        }
        return sb.reverse().toString();
    }
}
