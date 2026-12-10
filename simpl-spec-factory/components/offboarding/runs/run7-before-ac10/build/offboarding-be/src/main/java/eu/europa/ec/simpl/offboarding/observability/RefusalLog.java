package eu.europa.ec.simpl.offboarding.observability;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.web.Routes;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

/** Every refused call: one structured log line and the counter offboarding_refused_requests_total (A19, D144). */
public class RefusalLog {
    private static final Logger LOG = LogManager.getLogger(RefusalLog.class);
    private static final Pattern PARTICIPANT = Pattern.compile("^/v1/participants/([0-9a-fA-F-]{36})(/.*)?$");
    private final MeterRegistry registry;

    public RefusalLog(MeterRegistry registry) {
        this.registry = registry;
    }

    public void refused(HttpServletRequest request, ProblemType type) {
        String path = request.getRequestURI();
        String operation = Routes.operation(request.getMethod(), path);
        registry.counter(
                        "offboarding_refused_requests_total",
                        "operation",
                        operation,
                        "status",
                        String.valueOf(type.status()),
                        "reason",
                        type.code())
                .increment();
        Map<String, Object> fields = new HashMap<>();
        fields.put("event", "refusedRequest");
        fields.put("operation", operation);
        fields.put("status", type.status());
        fields.put("problemType", type.code());
        fields.put("method", request.getMethod());
        Matcher m = PARTICIPANT.matcher(path);
        if (m.matches()) {
            fields.put("participantId", m.group(1));
        }
        String user = userId();
        if (user != null) {
            fields.put("userId", user);
        }
        LOG.info(new LogEvent("refused " + request.getMethod() + " " + operation + " with " + type.status(), fields));
    }

    private static String userId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof Jwt jwt ? jwt.getSubject() : null;
    }
}
