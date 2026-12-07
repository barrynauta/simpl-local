package eu.simpl.offboarding.domain;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

/**
 * credentialId of a certificate (D104): 'z' followed by base58btc (Bitcoin alphabet) of the SHA-384 digest of the
 * DER-encoded SubjectPublicKeyInfo. Multibase base58btc has no library in the stack, so the 20-line encoder is here.
 */
public final class CredentialIdFunction {
    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private CredentialIdFunction() {
    }

    public static String of(X509Certificate cert) {
        return ofPublicKey(cert.getPublicKey().getEncoded());
    }

    public static String ofPublicKey(byte[] spkiDer) {
        try {
            return "z" + base58(MessageDigest.getInstance("SHA-384").digest(spkiDer));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-384 not available", e);
        }
    }

    static String base58(byte[] input) {
        StringBuilder sb = new StringBuilder();
        BigInteger n = new BigInteger(1, input);
        while (n.signum() > 0) {
            BigInteger[] qr = n.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            n = qr[0];
        }
        for (int i = 0; i < input.length && input[i] == 0; i++) {
            sb.append('1');
        }
        return sb.reverse().toString();
    }
}
