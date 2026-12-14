package eu.europa.ec.simpl.onboarding.web;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.JWTParser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Threat model T4: every change to templates, validation rules, MIME types and status labels is written to the
 * logger 'audit' with the actor, the method, the path and the outcome. The 'business' logger stays reserved for the
 * four request operations of D29.
 */
@Component
public class AdminAuditInterceptor implements HandlerInterceptor {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");
    private static final Set<String> CHANGES = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final String[] ADMIN_PATHS = {
        "/v1/onboardingProcedureTemplates", "/v1/mimeTypes", "/v1/onboardingStatus"
    };

    @Override
    public void afterCompletion(
            HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        String path = request.getRequestURI();
        if (!CHANGES.contains(method) || path == null || !isAdmin(path)) {
            return;
        }
        int status = response.getStatus();
        AUDIT.atInfo()
                .addKeyValue("operation", "admin_change")
                .addKeyValue("method", method)
                .addKeyValue("path", path)
                .addKeyValue("status", status)
                .addKeyValue("outcome", status < 400 ? "success" : "refused")
                .addKeyValue("actor", actor(request.getHeader("Authorization")))
                .log("Administration change " + method + " " + path + " answered " + status);
    }

    private static boolean isAdmin(String path) {
        for (String p : ADMIN_PATHS) {
            if (path.equals(p) || path.startsWith(p + "/")) {
                return true;
            }
        }
        return false;
    }

    private static String actor(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return "anonymous";
        }
        try {
            JWTClaimsSet claims =
                    JWTParser.parse(authorization.substring(7).trim()).getJWTClaimsSet();
            String user = claims.getStringClaim("preferred_username");
            String sub = claims.getSubject();
            return (user == null ? "" : user) + (sub == null ? "" : " (" + sub + ")");
        } catch (Exception e) {
            return "undecodable token";
        }
    }
}
