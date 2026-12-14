package eu.europa.ec.simpl.onboarding.logging;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;

/**
 * Business logs on logger 'business' (D29 as settled, SIMPL-32181, SIMPL-31516, D58): four lower-case operations.
 * Members are written in camelCase and, for log pipelines that expect it, also in snake_case. No token, e-mail address,
 * document content or eIDAS value is logged.
 */
@Component
public class BusinessLog {

    public static final String CREATED = "onboarding_request_created";
    public static final String STATUS_CHANGE = "onboarding_request_status_change";
    public static final String DELETED = "onboarding_request_deleted";
    public static final String ACCOUNT_DELETED = "applicant_account_deleted";

    private static final Logger LOG = LoggerFactory.getLogger("business");

    /** USER with the acting user's id, or SYSTEM when userId is null. */
    public record Actor(String userId) {
        public static final Actor SYSTEM = new Actor(null);

        public String type() {
            return userId == null ? "SYSTEM" : "USER";
        }
    }

    public void created(OnboardingRequestEntity r, Actor actor) {
        Map<String, Object> f = requestFields(r);
        f.put("applicantAccountId", r.getApplicantId());
        emit(CREATED, actor, f);
    }

    public void statusChange(OnboardingRequestEntity r, RequestStatus from, RequestStatus to, Actor actor) {
        Map<String, Object> f = requestFields(r);
        f.put("previousStatus", from.name());
        f.put("newStatus", to.name());
        f.put("fromStatus", from.name());
        f.put("toStatus", to.name());
        emit(STATUS_CHANGE, actor, f);
    }

    public void deleted(OnboardingRequestEntity r, Actor actor) {
        Map<String, Object> f = requestFields(r);
        f.put("creationDate", r.getCreationTimestamp().toString());
        if (r.getParticipantId() != null) {
            f.put("participantId", r.getParticipantId().toString());
        }
        emit(DELETED, actor, f);
    }

    public void accountDeleted(String applicantAccountId) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("applicantAccountId", applicantAccountId);
        emit(ACCOUNT_DELETED, Actor.SYSTEM, f);
    }

    private static Map<String, Object> requestFields(OnboardingRequestEntity r) {
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("onboardingRequestId", r.getId().toString());
        f.put("organization", r.getOrganization());
        f.put("participantType", r.getParticipantType());
        return f;
    }

    private void emit(String operation, Actor actor, Map<String, Object> fields) {
        LoggingEventBuilder b = LOG.atInfo()
                .addKeyValue("businessOperation", operation)
                .addKeyValue("business_operation", operation)
                .addKeyValue("actor", actor.type())
                .addKeyValue("actorType", actor.type());
        if (actor.userId() != null) {
            b = b.addKeyValue("userId", actor.userId()).addKeyValue("user_id", actor.userId());
        }
        for (Map.Entry<String, Object> e : fields.entrySet()) {
            b = b.addKeyValue(e.getKey(), e.getValue()).addKeyValue(snake(e.getKey()), e.getValue());
        }
        b.log(operation);
    }

    static String snake(String camel) {
        return camel.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(java.util.Locale.ROOT);
    }
}
