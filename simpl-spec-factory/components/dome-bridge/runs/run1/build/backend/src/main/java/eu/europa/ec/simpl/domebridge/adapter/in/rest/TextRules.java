package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

/** The formats of the contract for strings. */
final class TextRules {

    static final String NOT_STORABLE = "must not contain a null character or half a surrogate pair";

    private static final Pattern AI_SERVICE_ID = Pattern.compile("[A-Za-z0-9._~-]{1,200}");
    private static final Pattern SECRET_NAME = Pattern.compile("[a-z0-9][a-z0-9-]{0,62}");
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]{1,64}"
            + "@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*");

    private TextRules() {}

    static boolean isAiServiceId(String value) {
        return AI_SERVICE_ID.matcher(value).matches();
    }

    static boolean isSecretName(String value) {
        return SECRET_NAME.matcher(value).matches();
    }

    static boolean isEmail(String value) {
        return EMAIL.matcher(value).matches();
    }

    static boolean isAbsoluteUri(String value) {
        try {
            return new URI(value).isAbsolute();
        } catch (URISyntaxException _) {
            return false;
        }
    }

    /** PostgreSQL stores no null character, and half a surrogate pair is no character. */
    static boolean isStorable(String value) {
        return value.indexOf('\0') < 0
                && value.codePoints().noneMatch(c -> c >= Character.MIN_SURROGATE && c <= Character.MAX_SURROGATE);
    }
}
