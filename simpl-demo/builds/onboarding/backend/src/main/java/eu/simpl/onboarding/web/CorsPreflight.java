package eu.simpl.onboarding.web;

import jakarta.servlet.http.HttpServletRequest;

/** Recognises a CORS preflight request (only relevant when ONBOARDING_CORS_ALLOWED_ORIGINS is set, D26). */
final class CorsPreflight {

    private CorsPreflight() {}

    static boolean isPreflight(HttpServletRequest request) {
        return "OPTIONS".equals(request.getMethod())
                && request.getHeader("Origin") != null
                && request.getHeader("Access-Control-Request-Method") != null;
    }
}
