package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.logging.BusinessLog;
import eu.europa.ec.simpl.onboarding.notification.MailEvent;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingRequestEntity;
import java.time.Clock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Every status move goes through here (D7): sets lastStatusUpdateTimestamp, writes the status change business log
 * (D29) and queues the e-mails of D20.
 */
@Component
public class Transitions {

    private final BusinessLog businessLog;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public Transitions(BusinessLog businessLog, ApplicationEventPublisher events, Clock clock) {
        this.businessLog = businessLog;
        this.events = events;
        this.clock = clock;
    }

    public void move(OnboardingRequestEntity r, RequestStatus to, BusinessLog.Actor actor) {
        move(r, to, actor, false);
    }

    public void move(OnboardingRequestEntity r, RequestStatus to, BusinessLog.Actor actor, boolean automatic) {
        RequestStatus from = r.getStatus();
        r.changeStatus(to, clock.instant());
        businessLog.statusChange(r, from, to, actor);
        switch (to) {
            case IN_REVIEW -> events.publishEvent(MailEvent.of(MailEvent.Kind.NOTARY_REVIEW, r));
            case IN_PROGRESS -> events.publishEvent(MailEvent.of(MailEvent.Kind.APPLICANT_STATUS, r));
            case APPROVED -> {
                events.publishEvent(MailEvent.of(MailEvent.Kind.APPLICANT_STATUS, r));
                if (automatic) {
                    events.publishEvent(MailEvent.of(MailEvent.Kind.NOTARY_AUTO_APPROVED, r));
                }
            }
            case REJECTED -> events.publishEvent(MailEvent.of(MailEvent.Kind.APPLICANT_STATUS, r));
            case EVALUATING -> {
                // no e-mail
            }
        }
    }

    /** Expiry (D12): REJECTED with the cause, and the expiry e-mail instead of the status e-mail. */
    public void expire(OnboardingRequestEntity r, String cause) {
        RequestStatus from = r.getStatus();
        r.setRejectionCause(cause);
        r.changeStatus(RequestStatus.REJECTED, clock.instant());
        businessLog.statusChange(r, from, RequestStatus.REJECTED, BusinessLog.Actor.SYSTEM);
        events.publishEvent(MailEvent.of(MailEvent.Kind.APPLICANT_EXPIRED, r));
    }
}
