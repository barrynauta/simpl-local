package eu.simpl.offboarding.web;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Strict reading of the raw query string (D143): bad percent encoding, invalid UTF-8 and empty parameter
 * names answer 400; undeclared parameters are ignored; the declared 'states' parameter must hold enum values.
 */
public final class QueryStrings {

    private static final Set<String> STATES = Set.of("PENDING", "CONFIRMED", "CANCELLED", "EXPIRED");

    private QueryStrings() {
    }

    /** Null when the query string is acceptable for the operation, else the problem detail. */
    public static String problem(String rawQuery, String operationId) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }
        for (String part : rawQuery.split("&", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            int eq = part.indexOf('=');
            String name = decode(eq < 0 ? part : part.substring(0, eq));
            String value = eq < 0 ? "" : decode(part.substring(eq + 1));
            if (name == null || value == null) {
                return "The query string is not valid";
            }
            if (name.isEmpty()) {
                return "The query string has a parameter without a name";
            }
            if ("listForcedOffboardingRequests".equals(operationId) && "states".equals(name) && !STATES.contains(value)) {
                return "Query parameter 'states' must be one of PENDING, CONFIRMED, CANCELLED, EXPIRED";
            }
        }
        return null;
    }

    /** The values of 'states', already checked. */
    public static List<String> states(String rawQuery) {
        List<String> values = new ArrayList<>();
        if (rawQuery == null) {
            return values;
        }
        for (String part : rawQuery.split("&")) {
            int eq = part.indexOf('=');
            if (eq > 0 && "states".equals(decode(part.substring(0, eq)))) {
                values.add(decode(part.substring(eq + 1)));
            }
        }
        return values;
    }

    /** Percent and plus decoding with strict UTF-8; null when malformed. */
    static String decode(String text) {
        byte[] out = new byte[text.length()];
        int n = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '%') {
                if (i + 2 >= text.length()) {
                    return null;
                }
                int hi = Character.digit(text.charAt(i + 1), 16);
                int lo = Character.digit(text.charAt(i + 2), 16);
                if (hi < 0 || lo < 0) {
                    return null;
                }
                out[n++] = (byte) ((hi << 4) + lo);
                i += 2;
            } else if (c > 0x7F) {
                return null;
            } else {
                out[n++] = (byte) (c == '+' ? ' ' : c);
            }
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(out, 0, n)).toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }
}
