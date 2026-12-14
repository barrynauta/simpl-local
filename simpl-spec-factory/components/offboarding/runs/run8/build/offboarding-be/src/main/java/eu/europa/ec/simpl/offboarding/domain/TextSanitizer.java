package eu.europa.ec.simpl.offboarding.domain;

/** Cleans values from outside before they go into a message or a header (m25, D138, D151, OWASP-04). */
public final class TextSanitizer {

    public static final int MAX_PLACEHOLDER = 255;

    private TextSanitizer() {}

    /** Removes control characters (CR, LF and the rest) and cuts the value to 255 characters. */
    public static String placeholder(String value) {
        if (value == null) {
            return "";
        }
        String clean = value.codePoints()
                .filter(cp -> !Character.isISOControl(cp))
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        if (clean.codePointCount(0, clean.length()) <= MAX_PLACEHOLDER) {
            return clean;
        }
        return clean.substring(0, clean.offsetByCodePoints(0, MAX_PLACEHOLDER));
    }
}
