package eu.simpl.offboarding.domain;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

/**
 * credentialId of a certificate (D119, O8 assumed): 'z' followed by the base58btc encoding of the SHA-256
 * multihash (0x12 0x20 then the 32-byte digest) of the DER-encoded SubjectPublicKeyInfo.
 */
public final class CredentialIds {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private CredentialIds() {
    }

    public static String of(X509Certificate certificate) {
        return ofPublicKey(certificate.getPublicKey().getEncoded());
    }

    public static String ofPublicKey(byte[] subjectPublicKeyInfoDer) {
        byte[] digest = sha256(subjectPublicKeyInfoDer);
        byte[] multihash = new byte[digest.length + 2];
        multihash[0] = 0x12;
        multihash[1] = 0x20;
        System.arraycopy(digest, 0, multihash, 2, digest.length);
        return "z" + base58(multihash);
    }

    /** Base58btc (Bitcoin alphabet); leading zero bytes become '1'. */
    static String base58(byte[] input) {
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

    private static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
