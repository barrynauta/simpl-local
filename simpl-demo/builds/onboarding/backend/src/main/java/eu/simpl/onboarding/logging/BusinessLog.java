package eu.simpl.onboarding.logging;

import eu.simpl.onboarding.domain.ActorType;
import eu.simpl.onboarding.domain.RequestStatus;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;

/**
 * Business and security log (D29, D56, D58): one JSON line per event on stdout with logger name 'business'.
 * Never logs a token, password, document content, e-mail address or eIDAS value.
 */
@Component
public class BusinessLog {

    private static final Logger LOG = LoggerFactory.getLogger("business");

    /** Who caused the event: a user (with username) or the system. */
    public record Actor(ActorType type, String username) {
        public static final Actor SYSTEM = new Actor(ActorType.SYSTEM, null);

        public static Actor user(String username) {
            return new Actor(ActorType.USER, username);
        }
    }

    /** Facts about a request that a request event carries (SIMPL-31516, SIMPL-32181). */
    public record RequestFacts(
            UUID onboardingRequestId,
            String organization,
            String participantType,
            Instant creationTimestamp,
            String applicantUserId,
            UUID participantId) {}

    public void requestCreated(Actor actor, RequestFacts facts) {
        event("onboarding_request_created", actor, facts).log("Onboarding request created");
    }

    public void statusChanged(Actor actor, RequestFacts facts, RequestStatus from, RequestStatus to) {
        event("onboarding_request_status_changed", actor, facts)
                .addKeyValue("fromStatus", from.name())
                .addKeyValue("toStatus", to.name())
                .log("Onboarding request status changed");
    }

    public void requestDeleted(Actor actor, RequestFacts facts) {
        event("onboarding_request_deleted", actor, facts).log("Onboarding request deleted");
    }

    public void accountDeleted(String deletedUserId, UUID triggeringRequestId) {
        LoggingEventBuilder b =
                base("applicant_account_deleted", Actor.SYSTEM).addKeyValue("deletedUserId", deletedUserId);
        if (triggeringRequestId != null) {
            b = b.addKeyValue("onboardingRequestId", triggeringRequestId.toString());
        }
        b.log("Applicant account deleted");
    }

    public void accessDenied(String username, int status, String method, String path) {
        Actor actor = username == null ? new Actor(ActorType.USER, null) : Actor.user(username);
        base("access_denied", actor)
                .addKeyValue("httpStatus", status)
                .addKeyValue("httpMethod", method)
                .addKeyValue("path", path)
                .log("Access denied");
    }

    public void adminChange(String operation, Actor actor, String objectType, UUID objectId, String action) {
        base(operation, actor)
                .addKeyValue("objectType", objectType)
                .addKeyValue("objectId", objectId == null ? null : objectId.toString())
                .addKeyValue("action", action)
                .log("Administrative change");
    }

    public void identityAttributesChanged(Actor actor, String objectType, UUID objectId, int count) {
        base("identity_attributes_changed", actor)
                .addKeyValue("objectType", objectType)
                .addKeyValue(
                        objectType.equals("onboardingRequest") ? "onboardingRequestId" : "objectId",
                        objectId.toString())
                .addKeyValue("identityAttributeCount", count)
                .log("Identity attributes changed");
    }

    private LoggingEventBuilder event(String operation, Actor actor, RequestFacts facts) {
        LoggingEventBuilder b = base(operation, actor)
                .addKeyValue("onboardingRequestId", facts.onboardingRequestId().toString())
                .addKeyValue("organization", facts.organization())
                .addKeyValue("participantType", facts.participantType())
                .addKeyValue("creationTimestamp", iso(facts.creationTimestamp()));
        if (facts.applicantUserId() != null) {
            b = b.addKeyValue("applicantUserId", facts.applicantUserId());
        }
        if (facts.participantId() != null) {
            b = b.addKeyValue("participantId", facts.participantId().toString());
        }
        return b;
    }

    private LoggingEventBuilder base(String operation, Actor actor) {
        LoggingEventBuilder b = LOG.atInfo()
                .addKeyValue("timestamp", iso(Instant.now()))
                .addKeyValue("businessOperation", operation)
                .addKeyValue("actorType", actor.type().name());
        if (actor.type() == ActorType.USER && actor.username() != null) {
            b = b.addKeyValue("actorUsername", actor.username());
        }
        return b;
    }

    private static String iso(Instant instant) {
        return instant == null ? null : instant.truncatedTo(ChronoUnit.MILLIS).toString();
    }
}
