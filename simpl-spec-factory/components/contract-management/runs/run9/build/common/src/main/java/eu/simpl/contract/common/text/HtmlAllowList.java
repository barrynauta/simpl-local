package eu.simpl.contract.common.text;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/**
 * The HTML allow list of D30, checked with jsoup (REUSE-03). Content outside the list is refused,
 * never cleaned, so the stored text still matches its hash.
 */
public final class HtmlAllowList {

    private static final Safelist SAFELIST = new Safelist()
            .addTags(
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption", "p", "br", "ul", "ol", "li",
                    "strong", "em", "b", "i", "h1", "h2", "h3", "h4", "h5", "h6", "span", "div")
            .addAttributes(":all", "colspan", "rowspan");

    private HtmlAllowList() {}

    public static boolean isAllowed(String html) {
        return Jsoup.isValid(html, SAFELIST);
    }
}
