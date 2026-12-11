package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.domain.RequestEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.service.BusinessLog.Actor;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Component;

/** Every status change goes through here: timestamps, the business log (D29) and the e-mails (D20). */
@Component
public class Lifecycle {

    private final BusinessLog log;
    private final Notifier notifier;
    private final Mapper mapper;
    private final Clock clock;

    public Lifecycle(BusinessLog log, Notifier notifier, Mapper mapper, Clock clock) {
        this.log = log;
        this.notifier = notifier;
        this.mapper = mapper;
        this.clock = clock;
    }

    public Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    /** Moves a request; the caller has checked that the move is allowed. */
    public void move(RequestEntity r, RequestStatus to, Actor actor) {
        move(r, to, actor, false);
    }

    public void move(RequestEntity r, RequestStatus to, Actor actor, boolean automatic) {
        RequestStatus from = r.status;
        Instant now = now();
        r.status = to;
        r.lastStatusUpdateAt = now;
        r.updatedAt = now;
        if (to != RequestStatus.REJECTED) {
            r.rejectionCause = null;
        }
        log.statusChanged(actor, r, from, to);
        String label = mapper.label(to);
        switch (to) {
            case IN_REVIEW -> notifier.readyForReview(r.organization, label);
            case APPROVED -> {
                if (automatic) {
                    notifier.automaticallyApproved(r.organization, label);
                }
                notifier.toApplicant(r.applicantEmail, r.organization, label, null, label);
            }
            case REJECTED -> notifier.toApplicant(r.applicantEmail, r.organization, label, r.rejectionCause, label);
            case IN_PROGRESS -> notifier.toApplicant(r.applicantEmail, r.organization, label, null, label);
            default -> {
                // EVALUATING: no e-mail
            }
        }
    }
}
