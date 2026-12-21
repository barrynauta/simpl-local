package eu.simpl.contract.ui.service;

import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.store.ContractOfferStore;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The offer timeout of D15 (SIMPL-35692) on one replica at a time. A round pages through every
 * timed-out offer with a cursor; an offer whose reject fails stays CREATED and never blocks the others.
 */
@Component
public class OfferTimeoutJob {

    static final int PAGE = 50;
    private static final Logger LOG = LoggerFactory.getLogger(OfferTimeoutJob.class);

    private final ContractOfferStore store;
    private final OfferService offers;
    private final Clock clock;
    private final Duration timeout;

    public OfferTimeoutJob(
            ContractOfferStore store,
            OfferService offers,
            Clock clock,
            @Value("${OFFER_TIMEOUT:P7D}") Duration timeout) {
        this.store = store;
        this.offers = offers;
        this.clock = clock;
        this.timeout = timeout;
    }

    @Scheduled(cron = "${OFFER_TIMEOUT_CRON:0 0 1 * * *}")
    @SchedulerLock(name = "offerTimeout", lockAtMostFor = "PT30S", lockAtLeastFor = "PT1S")
    public void run() {
        try {
            runRound();
        } catch (RuntimeException e) {
            LOG.atWarn().setCause(e).log("offer timeout round could not run");
        }
    }

    int runRound() {
        Instant now = clock.instant();
        Instant createdBefore = now.minus(timeout);
        Instant afterCreated = Instant.EPOCH;
        String afterId = "";
        int terminated = 0;
        List<ContractOffer> page;
        do {
            page = store.timedOut(createdBefore, afterCreated, afterId, PAGE);
            for (ContractOffer offer : page) {
                if (terminateOne(offer, now)) {
                    terminated++;
                }
            }
            if (!page.isEmpty()) {
                ContractOffer last = page.get(page.size() - 1);
                afterCreated = last.createdDate();
                afterId = last.contractNegotiationId();
            }
        } while (page.size() == PAGE);
        return terminated;
    }

    private boolean terminateOne(ContractOffer offer, Instant now) {
        try {
            boolean done = offers.terminate(offer);
            if (done) {
                LOG.atInfo()
                        .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                        .log("usage contract offer terminated after the offer timeout");
            }
            return done;
        } catch (RuntimeException e) {
            store.markTimeoutAttempt(offer.contractNegotiationId(), now);
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .addKeyValue("reason", e.getMessage())
                    .log("offer timeout could not reject at the Contract Manager; the next round tries again");
            return false;
        }
    }
}
