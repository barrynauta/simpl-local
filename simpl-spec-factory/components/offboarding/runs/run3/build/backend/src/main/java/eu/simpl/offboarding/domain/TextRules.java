package eu.simpl.offboarding.domain;

import java.util.regex.Pattern;

/** Small text rules: the reason (V1), the correlation id (D127), placeholder cleaning (m25) and Accept (D5). */
public final class TextRules {
    public static final int REASON_MIN = 20;
    public static final int REASON_MAX = 2000;
    private static final Pattern CORRELATION = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
    private static final Pattern CONTROL = Pattern.compile("\\p{Cntrl}|[\\u2028\\u2029\\u0085]");

    private TextRules() {
    }

    /** Returns null when the reason is valid, else the problem detail. */
    public static String reasonProblem(String reason) {
        if (reason == null) {
            return "Body member 'reason' is required";
        }
        int length = reason.codePointCount(0, reason.length());
        if (length < REASON_MIN || length > REASON_MAX) {
            return "Body member 'reason' must have 20 to 2000 characters";
        }
        if (reason.isBlank()) {
            return "Body member 'reason' must not be only spaces";
        }
        return null;
    }

    public static boolean validCorrelationId(String value) {
        return value != null && CORRELATION.matcher(value).matches();
    }

    /** Removes control characters and cuts the value to 255 characters (OWASP-04). */
    public static String clean(String value) {
        if (value == null) {
            return "";
        }
        String cleaned = CONTROL.matcher(value).replaceAll("");
        return cleaned.length() > 255 ? cleaned.substring(0, 255) : cleaned;
    }

    /** True when the Accept header allows application/json or application/problem+json (absent allows all). */
    public static boolean acceptable(String accept) {
        if (accept == null || accept.isBlank()) {
            return true;
        }
        for (String range : accept.split(",")) {
            String[] parts = range.trim().split(";");
            String type = parts[0].trim().toLowerCase();
            if (zeroQuality(parts)) {
                continue;
            }
            if (type.equals("*/*") || type.equals("application/*") || type.equals("application/json")
                    || type.equals("application/problem+json")) {
                return true;
            }
        }
        return false;
    }

    private static boolean zeroQuality(String[] parts) {
        for (int i = 1; i < parts.length; i++) {
            String p = parts[i].trim().toLowerCase();
            if (p.startsWith("q=")) {
                try {
                    return Double.parseDouble(p.substring(2)) <= 0.0;
                } catch (NumberFormatException e) {
                    return false;
                }
            }
        }
        return false;
    }
}
