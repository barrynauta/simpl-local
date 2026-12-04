package eu.simpl.onboarding.logging;

import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;

/**
 * Business and security log lines with logger name 'business' (decision D29). No token, password, document content,
 * e-mail address or eIDAS value is ever passed here.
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

    /** Who acted: a user (with user name) or the system (jobs, evaluation). */
    public record Actor(String type, String username) {
        public static Actor user(String username) {
            return new Actor("USER", username);
        }

        public static Actor system() {
            return new Actor("SYSTEM", null);
        }
    }

    /** Optional request facts added to a line. */
    public record RequestFacts(
            UUID onboardingRequestId,
            String organization,
            String participantType,
            Instant creationTimestamp,
            UUID participantId) {}

    public Entry entry(String operation, Actor actor) {
        return new Entry(operation, actor);
    }

    /** A business log line being built. */
    public static final class Entry {
        private final LoggingEventBuilder builder;
        private final String operation;

        private Entry(String operation, Actor actor) {
            this.operation = operation;
            this.builder =
                    LOG.atInfo().addKeyValue("businessOperation", operation).addKeyValue("actorType", actor.type());
            if (actor.username() != null) {
                builder.addKeyValue("actorUsername", actor.username());
            }
        }

        public Entry request(RequestFacts facts) {
            builder.addKeyValue("onboardingRequestId", facts.onboardingRequestId());
            add("organization", facts.organization());
            add("participantType", facts.participantType());
            add("creationTimestamp", facts.creationTimestamp());
            add("participantId", facts.participantId());
            return this;
        }

        public Entry status(String from, String to) {
            add("fromStatus", from);
            add("toStatus", to);
            return this;
        }

        public Entry with(String key, Object value) {
            add(key, value);
            return this;
        }

        private void add(String key, Object value) {
            if (value != null) {
                builder.addKeyValue(key, value);
            }
        }

        public void log() {
            builder.setMessage(operation).log();
        }
    }
}
