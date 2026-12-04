package eu.simpl.onboarding.service;

import static net.logstash.logback.argument.StructuredArguments.entries;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

/**
 * Business and security events (D29, D56, D58): one JSON line per event on stdout, logger_name 'business'.
 * Never logs a token, password, document content, e-mail address or eIDAS value.
 */
@Component
public class BusinessLog {

    public static final String CREATED = "onboarding_request_created";
    public static final String STATUS_CHANGED = "onboarding_request_status_changed";
    public static final String DELETED = "onboarding_request_deleted";
    public static final String ACCOUNT_DELETED = "applicant_account_deleted";
    public static final String ACCESS_DENIED = "access_denied";
    public static final String TEMPLATE_CHANGED = "template_changed";
    public static final String RULE_CHANGED = "validation_rule_changed";
    public static final String MIME_TYPE_CHANGED = "mime_type_changed";
    public static final String IDENTITY_ATTRIBUTES_CHANGED = "identity_attributes_changed";

    private static final Logger LOG = LoggerFactory.getLogger("business");

    /** A fluent event; actor null means SYSTEM. */
    public Event event(String operation, String actorUsername) {
        return new Event(operation, actorUsername);
    }

    public void statusChanged(String actor, UUID requestId, Object from, Object to) {
        event(STATUS_CHANGED, actor).request(requestId).put("fromStatus", String.valueOf(from))
                .put("toStatus", String.valueOf(to)).log();
    }

    public final class Event {
        private final Map<String, Object> fields = new LinkedHashMap<>();

        private Event(String operation, String actorUsername) {
            fields.put("timestamp", Instant.now().truncatedTo(ChronoUnit.MILLIS).toString());
            fields.put("businessOperation", operation);
            fields.put("actorType", actorUsername == null ? "SYSTEM" : "USER");
            if (actorUsername != null) {
                fields.put("actorUsername", actorUsername);
            }
        }

        public Event request(UUID id) {
            if (id != null) {
                fields.put("onboardingRequestId", id.toString());
            }
            return this;
        }

        public Event put(String key, Object value) {
            if (value != null) {
                fields.put(key, value instanceof UUID ? value.toString() : value);
            }
            return this;
        }

        public void log() {
            // traceId comes from the MDC (Micrometer Tracing); when no trace is active (jobs) one is created.
            if (MDC.get("traceId") == null) {
                fields.put("traceId", UUID.randomUUID().toString().replace("-", ""));
            }
            LOG.info("{}", fields.get("businessOperation"), entries(fields));
        }
    }
}
