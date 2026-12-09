package eu.europa.ec.simpl.offboarding.web;

import jakarta.servlet.http.HttpServletRequest;

/** Request attributes shared by the filters, the controllers and the refusal log. */
public final class RequestContext {
    public static final String OPERATION = "offboarding.operation";
    public static final String PARTICIPANT = "offboarding.participantId";
    public static final String REASON = "offboarding.reason";
    public static final String CORRELATION = "offboarding.correlationId";
    public static final String TRACEPARENT = "offboarding.traceparent";
    public static final String LOGGED = "offboarding.logged";
    public static final String BAD_QUERY = "offboarding.badQuery";

    private RequestContext() {}

    public static String attr(HttpServletRequest r, String name) {
        Object v = r.getAttribute(name);
        return v == null ? null : v.toString();
    }
}
