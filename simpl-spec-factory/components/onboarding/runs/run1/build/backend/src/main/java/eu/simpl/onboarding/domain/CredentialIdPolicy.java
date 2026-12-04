package eu.simpl.onboarding.domain;

import java.math.BigInteger;

/**
 * credentialId must be a base58btc string (Bitcoin alphabet, no multibase prefix) that decodes to exactly 48 bytes, a
 * SHA-384 digest (decision D18). Base58 has no codec in the JDK or the framework, so this small decoder follows the
 * published Bitcoin alphabet; it handles no secret.
 */
public final class CredentialIdPolicy {

    private static final String ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);
    private static final int DIGEST_BYTES = 48;
    private static final int MAX_LENGTH = 255;

    private CredentialIdPolicy() {}

    /**
     * Validates a credentialId.
     *
     * @param value the candidate
     * @return true when it decodes to exactly 48 bytes
     */
    public static boolean isValid(String value) {
        if (value == null || value.isEmpty() || value.length() > MAX_LENGTH) {
            return false;
        }
        byte[] decoded = decode(value);
        return decoded != null && decoded.length == DIGEST_BYTES;
    }

    /**
     * Decodes a base58btc string.
     *
     * @param value the encoded text
     * @return the bytes, or null when the text has a character outside the alphabet
     */
    static byte[] decode(String value) {
        BigInteger number = BigInteger.ZERO;
        int leadingZeros = 0;
        boolean leading = true;
        for (char c : value.toCharArray()) {
            int digit = ALPHABET.indexOf(c);
            if (digit < 0) {
                return null;
            }
            if (leading && digit == 0) {
                leadingZeros++;
            } else {
                leading = false;
            }
            number = number.multiply(BASE).add(BigInteger.valueOf(digit));
        }
        byte[] magnitude = number.signum() == 0 ? new byte[0] : stripSign(number.toByteArray());
        byte[] result = new byte[leadingZeros + magnitude.length];
        System.arraycopy(magnitude, 0, result, leadingZeros, magnitude.length);
        return result;
    }

    /**
     * Encodes bytes as base58btc (used by tests and the smoke script generator).
     *
     * @param bytes the bytes
     * @return the encoded text
     */
    public static String encode(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        BigInteger number = new BigInteger(1, bytes);
        while (number.signum() > 0) {
            BigInteger[] qr = number.divideAndRemainder(BASE);
            sb.append(ALPHABET.charAt(qr[1].intValue()));
            number = qr[0];
        }
        for (byte b : bytes) {
            if (b != 0) {
                break;
            }
            sb.append(ALPHABET.charAt(0));
        }
        return sb.reverse().toString();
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
