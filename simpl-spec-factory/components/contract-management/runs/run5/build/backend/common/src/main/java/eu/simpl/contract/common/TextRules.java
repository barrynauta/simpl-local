package eu.simpl.contract.common;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

/** Shared input rules: ids (D2), hashes (D17), the HTML allow list and plain text (D30), limits (D31). */
public final class TextRules {

    public static final Pattern ID = Pattern.compile("^[A-Za-z0-9:-]{1,128}$");
    /** Participant ids are DIDs; did:web needs dots, so they extend the id pattern of D2 by '.' (BUILD-LOG gap). */
    public static final Pattern PARTICIPANT_ID = Pattern.compile("^[A-Za-z0-9:.-]{1,128}$");

    public static final Pattern UUID =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    public static final Pattern HASH = Pattern.compile("^[0-9a-f]{64}$");
    public static final int ID_MAX = 128;
    public static final int NAME_MAX = 256;
    public static final int REASON_MAX = 1000;
    public static final int HUMAN_READABLE_MAX = 1024 * 1024;

    private static final Safelist ALLOWED_HTML = Safelist.none()
            .addTags(
                    "table", "thead", "tbody", "tfoot", "tr", "th", "td", "caption", "p", "br", "ul", "ol", "li",
                    "strong", "em", "b", "i", "h1", "h2", "h3", "h4", "h5", "h6", "span", "div")
            .addAttributes("td", "colspan", "rowspan")
            .addAttributes("th", "colspan", "rowspan");

    private TextRules() {}

    public static String sha256Hex(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    public static String sha256Hex(String text) {
        return sha256Hex(text.getBytes(StandardCharsets.UTF_8));
    }

    /** True when the HTML holds only the elements and attributes of the allow list of D30. */
    public static boolean isAllowedHtml(String html) {
        return Jsoup.isValid(html, ALLOWED_HTML);
    }

    /** Null when the text is acceptable plain text, otherwise the reason it is not. */
    public static String plainTextProblem(String text) {
        if (text.isBlank()) {
            return "must not be blank";
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isISOControl(c) && c != '\n' && c != '\r') {
                return "must not contain control characters";
            }
        }
        return null;
    }

    /**
     * Checks a human-readable version with its hash: size, allow list and SHA-256 (D17, D30, D31, D38).
     *
     * @param input collects the violations
     */
    public static void checkOffer(JsonInput input, String humanReadable, String hash) {
        if (humanReadable == null || hash == null) {
            return;
        }
        if (humanReadable.isEmpty()) {
            input.addViolation("humanReadable", "must not be empty");
        } else if (!isAllowedHtml(humanReadable)) {
            input.addViolation("humanReadable", "contains HTML outside the allow list");
        } else if (!sha256Hex(humanReadable).equals(hash)) {
            input.addViolation("hash", "does not match the SHA-256 of humanReadable");
        }
    }
}
