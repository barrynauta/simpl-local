package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import jakarta.servlet.http.HttpServletRequest;

/** What the filters learn about a request and later steps need. */
final class RequestFacts {

    private static final String USER = RequestFacts.class.getName() + ".user";
    private static final String TARGET = RequestFacts.class.getName() + ".target";
    private static final String BODY = RequestFacts.class.getName() + ".body";
    private static final String ANONYMOUS = "anonymous";

    private RequestFacts() {}

    static void user(HttpServletRequest request, String user) {
        request.setAttribute(USER, user);
    }

    /** The caller, or anonymous without a valid token (D25). */
    static String user(HttpServletRequest request) {
        return request.getAttribute(USER) instanceof String user ? user : ANONYMOUS;
    }

    static void target(HttpServletRequest request, String aiServiceId) {
        request.setAttribute(TARGET, aiServiceId);
    }

    /** The AI service the call is about, or null. */
    static String target(HttpServletRequest request) {
        return (String) request.getAttribute(TARGET);
    }

    static void body(HttpServletRequest request, byte[] body) {
        request.setAttribute(BODY, body);
    }

    static byte[] body(HttpServletRequest request) {
        return request.getAttribute(BODY) instanceof byte[] body ? body : new byte[0];
    }
}
