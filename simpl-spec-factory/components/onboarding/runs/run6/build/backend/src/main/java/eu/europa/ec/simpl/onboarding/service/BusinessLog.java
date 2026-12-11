package eu.europa.ec.simpl.onboarding.service;

import static net.logstash.logback.argument.StructuredArguments.entries;

import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Business log of D29: operation names as SIMPL-32181 and SIMPL-31516 write them, in lower case. Logger 'business', four lower-case events, the fields as top-level JSON members. The trace id
 * of the call is a field too, added from the MDC by the encoder (REG-002). No token, document content or eIDAS value is logged.
 */
@Component
public class BusinessLog {

    public static final String CREATED = "onboarding_request_created";
    public static final String STATUS_CHANGED = "onboarding_request_status_change";
    public static final String DELETED = "onboarding_request_deleted";
    public static final String ACCOUNT_DELETED = "applicant_account_deleted";

    private static final Logger LOG = LoggerFactory.getLogger("business");

    private final ParticipantTypes participantTypes;

    public BusinessLog(ParticipantTypes participantTypes) {
        this.participantTypes = participantTypes;
    }

    /** Who did it: a user name, or null for the system (jobs). */
    public record Actor(String username) {
        public static final Actor SYSTEM = new Actor(null);

        public boolean isSystem() {
            return username == null;
        }
    }

    public void created(Actor actor, RequestEntity r) {
        write(CREATED, actor, r, null, r.status);
    }

    public void statusChanged(Actor actor, RequestEntity r, RequestStatus from, RequestStatus to) {
        write(STATUS_CHANGED, actor, r, from, to);
    }

    public void deleted(Actor actor, RequestEntity r) {
        write(DELETED, actor, r, r.status, null);
    }

    public void accountDeleted(String applicantAccountId) {
        Map<String, Object> f = base(ACCOUNT_DELETED, Actor.SYSTEM);
        f.put("applicant_account_id", applicantAccountId);
        LOG.info("{}", ACCOUNT_DELETED, entries(f));
    }

    private void write(String op, Actor actor, RequestEntity r, RequestStatus from, RequestStatus to) {
        Map<String, Object> f = base(op, actor);
        f.put("onboardingRequestId", r.id.toString());
        f.put("organization", r.organization);
        f.put("participantType", participantTypes.value(r.participantTypeId));
        if (from != null) {
            f.put("fromStatus", from.name());
        }
        if (to != null) {
            f.put("toStatus", to.name());
        }
        if (op.equals(CREATED)) {
            // SIMPL-32181 AC1: the identifier of the applicant account
            f.put("applicantAccountId", r.applicantSub);
        }
        if (op.equals(DELETED)) {
            // SIMPL-31516 AC1, AC2, AC4: creation date, and the linked participant of an approved request
            if (r.createdAt != null) {
                f.put("creationDate", r.createdAt.toString());
            }
            if (r.participantId != null) {
                f.put("participantId", r.participantId.toString());
            }
        }
        LOG.info("{}", op, entries(f));
    }

    private static Map<String, Object> base(String op, Actor actor) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("businessOperation", op);
        f.put("actorType", actor.isSystem() ? "SYSTEM" : "USER");
        if (!actor.isSystem()) {
            f.put("actorUsername", actor.username());
        }
        return f;
    }
}
