package eu.simpl.onboarding.web;

import jakarta.servlet.http.HttpServletResponse;

/** Headers on every response (D26). */
public final class SecurityHeaders {

    private SecurityHeaders() {}

    public static void apply(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Vary", "Accept");
    }
}
