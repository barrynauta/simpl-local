package eu.simpl.onboarding.domain;

import eu.simpl.onboarding.domain.Enums.TimeUnit;
import java.math.BigInteger;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Small pure checks of the decisions: credentialId (D18), document signatures (D11), expiry (D12), URIs (D22). */
public final class Checks {

    private static final String BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger FIFTY_EIGHT = BigInteger.valueOf(58);

    private Checks() {
    }

    /**
     * Decodes a base58btc string (Bitcoin alphabet, no multibase prefix). Empty when a character is not in the
     * alphabet. No maintained small library for base58 is on Maven Central, so the 20-line decoder is here.
     */
    public static Optional<byte[]> base58Decode(String s) {
        if (s == null || s.isEmpty()) {
            return Optional.empty();
        }
        BigInteger value = BigInteger.ZERO;
        int leadingZeros = 0;
        boolean leading = true;
        for (char c : s.toCharArray()) {
            int digit = BASE58_ALPHABET.indexOf(c);
            if (digit < 0) {
                return Optional.empty();
            }
            if (leading && digit == 0) {
                leadingZeros++;
            } else {
                leading = false;
            }
            value = value.multiply(FIFTY_EIGHT).add(BigInteger.valueOf(digit));
        }
        byte[] raw = value.toByteArray();
        int strip = raw[0] == 0 ? 1 : 0; // sign byte, or the single byte of zero
        byte[] out = new byte[leadingZeros + raw.length - strip];
        System.arraycopy(raw, strip, out, leadingZeros, raw.length - strip);
        return Optional.of(out);
    }

    /** D18: base58btc that decodes to exactly 48 bytes (a SHA-384 digest). */
    public static boolean isCredentialId(String s) {
        return base58Decode(s).map(b -> b.length == 48).orElse(false);
    }

    /** D11: for PDF, PNG and JPEG the first bytes must match the type; other types are not checked. */
    public static boolean signatureMatches(String mimeType, byte[] content) {
        String type = mimeType == null ? "" : mimeType.toLowerCase(Locale.ROOT);
        return switch (type) {
            case "application/pdf" -> startsWith(content, new byte[] {'%', 'P', 'D', 'F', '-'});
            case "image/png" -> startsWith(content, new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
            case "image/jpeg" -> startsWith(content, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
            default -> true;
        };
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    /** D12, E6: the expiry instant of an IN_PROGRESS request; one HOUR lasts hourLength. */
    public static Instant expiryInstant(Instant lastStatusUpdate, long timeframe, TimeUnit unit, Duration hourLength) {
        return lastStatusUpdate.plus(hourLength.multipliedBy(timeframe * unit.hours()));
    }

    /** D22: https, no user information, host on the allow list (empty list: nothing is allowed). */
    public static boolean validationUriAllowed(String uri, List<String> allowedHosts) {
        if (uri == null) {
            return false;
        }
        try {
            URI parsed = new URI(uri);
            if (!"https".equalsIgnoreCase(parsed.getScheme()) || parsed.getRawUserInfo() != null
                    || parsed.getHost() == null || uri.contains("@")) {
                return false;
            }
            return allowedHosts.contains(parsed.getHost().toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return false;
        }
    }

    /** Organisation names are compared ignoring case and surrounding spaces (D15). */
    public static String organisationKey(String organisation) {
        return organisation.strip().toLowerCase(Locale.ROOT);
    }
}
