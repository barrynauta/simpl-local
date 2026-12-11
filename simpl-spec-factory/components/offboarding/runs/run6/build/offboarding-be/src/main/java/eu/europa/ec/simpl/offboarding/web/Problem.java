package eu.europa.ec.simpl.offboarding.web;

import java.util.UUID;

/** RFC 9457 problem with exactly the members of D4. */
public record Problem(String type, String title, int status, String detail, String instance) {
    public static Problem of(ProblemType t, String detail) {
        String d = detail == null ? t.title() : detail;
        if (d.length() > 1000) {
            d = d.substring(0, 1000);
        }
        return new Problem(t.uri(), t.title(), t.status(), d, "urn:uuid:" + UUID.randomUUID());
    }
}
