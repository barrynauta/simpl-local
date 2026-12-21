package eu.simpl.contract.common.text;

/** Rules for plain text from users and the other party (D30): no control characters except line breaks. */
public final class PlainText {

    private PlainText() {}

    public static boolean hasForbiddenControl(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\n' || c == '\r') {
                continue;
            }
            if (Character.isISOControl(c)) {
                return true;
            }
        }
        return false;
    }
}
