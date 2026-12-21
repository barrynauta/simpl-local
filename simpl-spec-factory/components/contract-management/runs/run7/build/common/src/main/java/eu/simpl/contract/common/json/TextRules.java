package eu.simpl.contract.common.json;

/** Plain text rules of D30. */
public final class TextRules {
    private TextRules() {}

    /** True when the text has no control characters other than line breaks and tabs. */
    public static boolean isPlainText(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t') {
                return false;
            }
        }
        return true;
    }
}
