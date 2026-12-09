package eu.simpl.onboarding.domain;

/** Plain text rule (D25): newline and tab allowed, other control characters refused. */
public final class PlainText {

    private PlainText() {}

    public static boolean isPlainText(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if ((c < 0x20 && c != '\n' && c != '\t') || c == 0x7F) {
                return false;
            }
        }
        return true;
    }

    /** True when the text is null, empty or only whitespace (stored as absent, D21, D57). */
    public static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
