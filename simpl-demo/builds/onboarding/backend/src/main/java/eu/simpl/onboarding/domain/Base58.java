package eu.simpl.onboarding.domain;

import java.math.BigInteger;
import java.util.Optional;

/** Decoder for base58btc (Bitcoin alphabet, no multibase prefix), used for credentialId (D18). */
public final class Base58 {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);

    private Base58() {}

    /** Decodes a base58btc string, or empty when it holds a character outside the alphabet. */
    public static Optional<byte[]> decode(String input) {
        BigInteger value = BigInteger.ZERO;
        for (char c : input.toCharArray()) {
            int digit = ALPHABET.indexOf(c);
            if (digit < 0) {
                return Optional.empty();
            }
            value = value.multiply(BASE).add(BigInteger.valueOf(digit));
        }
        byte[] magnitude = value.signum() == 0 ? new byte[0] : stripSign(value.toByteArray());
        int leadingZeros = 0;
        while (leadingZeros < input.length() && input.charAt(leadingZeros) == '1') {
            leadingZeros++;
        }
        byte[] out = new byte[leadingZeros + magnitude.length];
        System.arraycopy(magnitude, 0, out, leadingZeros, magnitude.length);
        return Optional.of(out);
    }

    /** Encodes bytes as base58btc (used by tests and fixtures). */
    public static String encode(byte[] data) {
        BigInteger value = new BigInteger(1, data);
        StringBuilder sb = new StringBuilder();
        while (value.signum() > 0) {
            BigInteger[] qr = value.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            value = qr[0];
        }
        for (int i = 0; i < data.length && data[i] == 0; i++) {
            sb.append('1');
        }
        return sb.reverse().toString();
    }

    /** A credentialId is valid when it decodes to exactly 48 bytes, a SHA-384 digest (D18). */
    public static boolean isCredentialId(String input) {
        return input != null
                && !input.isEmpty()
                && decode(input).map(b -> b.length == 48).orElse(false);
    }

    private static byte[] stripSign(byte[] bytes) {
        if (bytes.length > 1 && bytes[0] == 0) {
            byte[] trimmed = new byte[bytes.length - 1];
            System.arraycopy(bytes, 1, trimmed, 0, trimmed.length);
            return trimmed;
        }
        return bytes;
    }
}
