package eu.simpl.onboarding.service;

import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.persistence.RequestEntity;
import java.time.Instant;
import org.springframework.stereotype.Component;

/** Applies a status change: timestamps (D7) and the business log (D29). The caller holds the transaction. */
@Component
public class Transitions {

    private final BusinessLog log;

    public Transitions(BusinessLog log) {
        this.log = log;
    }

    /** actor null means SYSTEM. */
    public void move(RequestEntity r, RequestStatus to, String actor) {
        String from = r.getStatus();
        Instant now = MimeTypeService.now();
        r.setStatus(to.name());
        r.setLastStatusUpdateAt(now);
        r.setUpdatedAt(now);
        if (to != RequestStatus.EVALUATING) {
            r.setEvaluationStartedAt(null);
        }
        log.statusChanged(actor, r.getId(), from, to.name());
    }
}
