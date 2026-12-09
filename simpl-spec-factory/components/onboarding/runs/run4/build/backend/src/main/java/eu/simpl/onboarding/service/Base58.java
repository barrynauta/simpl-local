package eu.simpl.onboarding.service;

import java.math.BigInteger;

/** Base58btc (Bitcoin alphabet) decoding, to check a credentialId is the base58 of a SHA-384 digest (D18). */
public final class Base58 {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private Base58() {
    }

    /** Decodes a base58btc string; null when a character is outside the alphabet. */
    public static byte[] decode(String s) {
        if (s == null || s.isEmpty()) {
            return null;
        }
        BigInteger n = BigInteger.ZERO;
        for (char c : s.toCharArray()) {
            int d = ALPHABET.indexOf(c);
            if (d < 0) {
                return null;
            }
            n = n.multiply(BASE).add(BigInteger.valueOf(d));
        }
        int leadingZeros = 0;
        while (leadingZeros < s.length() && s.charAt(leadingZeros) == '1') {
            leadingZeros++;
        }
        byte[] body = n.signum() == 0 ? new byte[0] : n.toByteArray();
        int start = body.length > 1 && body[0] == 0 ? 1 : 0;
        if (n.signum() == 0) {
            start = 0;
        }
        byte[] out = new byte[leadingZeros + body.length - start];
        System.arraycopy(body, start, out, leadingZeros, body.length - start);
        return out;
    }

    public static String encode(byte[] input) {
        BigInteger n = new BigInteger(1, input);
        StringBuilder sb = new StringBuilder();
        while (n.signum() > 0) {
            BigInteger[] qr = n.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            n = qr[0];
        }
        for (byte b : input) {
            if (b != 0) {
                break;
            }
            sb.append('1');
        }
        return sb.reverse().toString();
    }

    /** True when the value is base58btc and decodes to exactly 48 bytes (a SHA-384 digest). */
    public static boolean isSha384Id(String value) {
        byte[] b = decode(value);
        return b != null && b.length == 48;
    }
}
