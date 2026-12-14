package eu.europa.ec.simpl.offboarding.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/** Maps a request to its OpenAPI operationId, for the refused-call metric and the log line. */
@Component
public class OperationResolver {

    public String resolve(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();
        if (path.endsWith("/confirmation")) {
            return "confirmForcedOffboardingRequest";
        }
        if (path.endsWith("/cancellation")) {
            return "cancelForcedOffboardingRequest";
        }
        if (path.contains("/forcedOffboardingRequests")) {
            return "POST".equals(method) ? "createForcedOffboardingRequest" : "listForcedOffboardingRequests";
        }
        if (path.contains("/offboardings/")) {
            return "getOffboarding";
        }
        if (path.contains("/offboardings")) {
            return "offboardParticipant";
        }
        return null;
    }
}
