package eu.simpl.onboarding.request;

import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.domain.OnboardingStatus;
import eu.simpl.onboarding.domain.RequestStateMachine;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.notification.NotificationService;
import eu.simpl.onboarding.persistence.RequestEntity;
import java.time.Clock;
import org.springframework.stereotype.Component;

/**
 * Applies one transition of the state machine: checks it (409 invalidState otherwise), sets the status and
 * lastStatusUpdateTimestamp, writes the status change business log and schedules the e-mails (decisions D7, D20,
 * D29). The caller is inside a transaction.
 */
@Component
public class StatusChanger {

    private final BusinessLog businessLog;
    private final NotificationService notifications;
    private final Clock clock;

    public StatusChanger(BusinessLog businessLog, NotificationService notifications, Clock clock) {
        this.businessLog = businessLog;
        this.notifications = notifications;
        this.clock = clock;
    }

    /**
     * Checks a transition without applying it.
     *
     * @param request the request
     * @param transition the transition
     * @return the target status
     * @throws ApiException 409 invalidState when not allowed
     */
    public OnboardingStatus check(RequestEntity request, RequestStateMachine.Transition transition) {
        return RequestStateMachine.target(request.getStatus(), transition)
                .orElseThrow(() -> ApiException.invalidState(Messages.OPERATION_NOT_PERMITTED));
    }

    /**
     * Applies a transition.
     *
     * @param request the request
     * @param transition the transition
     * @param actor who acts
     */
    public void apply(RequestEntity request, RequestStateMachine.Transition transition, BusinessLog.Actor actor) {
        OnboardingStatus from = request.getStatus();
        OnboardingStatus to = check(request, transition);
        request.changeStatus(to, clock.instant());
        businessLog
                .entry(BusinessLog.STATUS_CHANGED, actor)
                .request(facts(request))
                .status(from.name(), to.name())
                .log();
        notifications.statusChanged(request);
    }

    public static BusinessLog.RequestFacts facts(RequestEntity r) {
        return new BusinessLog.RequestFacts(
                r.getId(), r.getOrganization(), r.getParticipantType().name(), r.getCreatedAt(), r.getParticipantId());
    }
}
