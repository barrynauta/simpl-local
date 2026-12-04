package eu.simpl.onboarding.domain;

/** Comments and application instructions are plain text (decision D25): no control characters except newline and tab. */
public final class PlainText {

    private PlainText() {}

    /**
     * Checks a text.
     *
     * @param text the text, may be null
     * @return true when null or free of forbidden control characters
     */
    public static boolean isPlainText(String text) {
        if (text == null) {
            return true;
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n' || c == '\t') {
                continue;
            }
            if (Character.isISOControl(c)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks that a text is present and not only whitespace.
     *
     * @param text the text
     * @return true when it has at least one non-whitespace character
     */
    public static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }
}
