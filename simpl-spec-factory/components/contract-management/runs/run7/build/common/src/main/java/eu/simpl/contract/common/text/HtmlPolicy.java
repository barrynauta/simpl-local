package eu.simpl.contract.common.text;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * The HTML allow list of D30, checked with jsoup (REUSE-03). Content outside the list is refused, not cleaned, so the
 * stored text still matches its hash.
 */
public final class HtmlPolicy {
    private static final Safelist ALLOWED = new Safelist()
            .addTags(
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption", "p", "br", "ul", "ol", "li",
                    "strong", "em", "b", "i", "h1", "h2", "h3", "h4", "h5", "h6", "span", "div")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan");

    private HtmlPolicy() {}

    public static boolean isAllowed(String html) {
        return Jsoup.isValid(html, ALLOWED);
    }
}
