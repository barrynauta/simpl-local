package eu.europa.ec.simpl.onboarding.util;

import java.math.BigInteger;

/** base58btc (Bitcoin alphabet, no multibase prefix), used to check credentialId (D18). */
public final class Base58 {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private Base58() {}

    /**
     * Decodes a base58btc string.
     *
     * @param s the text
     * @return the bytes, or null when a character is outside the alphabet or the text is empty
     */
    public static byte[] decode(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        BigInteger value = BigInteger.ZERO;
        int zeros = 0;
        boolean leading = true;
        for (char c : s.toCharArray()) {
            int digit = ALPHABET.indexOf(c);
            if (digit < 0) {
                return null;
            }
            if (leading && digit == 0) {
                zeros++;
            } else {
                leading = false;
            }
            value = value.multiply(BASE).add(BigInteger.valueOf(digit));
        }
        byte[] raw = value.signum() == 0 ? new byte[0] : value.toByteArray();
        int start = raw.length > 1 && raw[0] == 0 ? 1 : 0;
        if (value.signum() == 0) {
            start = 0;
        }
        byte[] out = new byte[zeros + raw.length - start];
        System.arraycopy(raw, start, out, zeros, raw.length - start);
        return out;
    }

    /** Encodes bytes as base58btc. */
    public static String encode(byte[] bytes) {
        BigInteger value = new BigInteger(1, bytes);
        StringBuilder sb = new StringBuilder();
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            value = qr[0];
        }
        for (byte b : bytes) {
            if (b != 0) {
                break;
            }
            sb.append('1');
        }
        return sb.reverse().toString();
    }

    /** True when the text is base58btc and decodes to exactly 48 bytes (a SHA-384 digest). */
    public static boolean isCredentialId(String s) {
        byte[] b = decode(s);
        return b != null && b.length == 48;
    }
}
