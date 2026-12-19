package eu.simpl.contract.common;

import java.nio.charset.StandardCharsets;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/** Checks of content from the other party (D30) and of the offer hash (D17), using jsoup's safelist. */
public final class ContentRules {

    /** humanReadable up to 1 MiB (D31). */
    public static final int MAX_HUMAN_READABLE_BYTES = 1024 * 1024;

    private static final Safelist ALLOW_LIST = new Safelist()
            .addTags(
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption", "p", "br", "ul", "ol", "li",
                    "strong", "em", "b", "i", "h1", "h2", "h3", "h4", "h5", "h6", "span", "div")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan");

    private ContentRules() {}

    /**
     * Tells whether the HTML stays inside the allow list of D30 (refused, never cleaned).
     *
     * @param html the human-readable version
     * @return true when allowed
     */
    public static boolean isAllowedHtml(String html) {
        return Jsoup.isValid(html, ALLOW_LIST);
    }

    /**
     * Tells whether plain text has no control characters other than line breaks (D30). Markup is not refused:
     * plain text is stored as given, returned JSON-encoded and never interpreted as HTML.
     *
     * @param text the text
     * @return true when clean
     */
    public static boolean isPlainText(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\r') {
                return false;
            }
        }
        return true;
    }

    /**
     * Tells whether a value carries a control character other than tab, line feed and carriage return. NUL in
     * particular cannot be stored (PostgreSQL text), so it is refused at the edge with 400.
     *
     * @param text value
     * @return true when one is present
     */
    public static boolean hasControlCharacters(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t') {
                return true;
            }
        }
        return false;
    }

    public static boolean exceedsHumanReadableLimit(String html) {
        return html.getBytes(StandardCharsets.UTF_8).length > MAX_HUMAN_READABLE_BYTES;
    }
}
