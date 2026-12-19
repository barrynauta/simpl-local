package eu.simpl.contract.ui.service;

import eu.simpl.contract.ui.config.UiProperties;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.persistence.ContractOfferRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Offer timeout scheduler (D15, SIMPL-35692): terminates every CREATED offer whose age is at or over
 * OFFER_TIMEOUT. Pages through the whole backlog by (createdDate, id), so offers that keep failing never hold back
 * the ones behind them; a failed offer stays CREATED and is tried again next round.
 */
@Component
public class OfferTimeoutJob {

    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(OfferTimeoutJob.class);

    private final ContractOfferRepository repository;
    private final OfferService offers;
    private final Clock clock;
    private final Duration timeout;

    public OfferTimeoutJob(ContractOfferRepository repository, OfferService offers, Clock clock, UiProperties props) {
        this.repository = repository;
        this.offers = offers;
        this.clock = clock;
        this.timeout = props.offerTimeout();
    }

    @Scheduled(cron = "${ui.offer-timeout-cron}")
    @SchedulerLock(name = "offerTimeout")
    public void run() {
        runOnce();
    }

    /** One round over all expired offers; returns the number terminated. */
    public int runOnce() {
        Instant limit = clock.instant().minus(timeout);
        Instant afterDate = Instant.EPOCH;
        String afterId = "";
        int terminated = 0;
        List<ContractOffer> page;
        do {
            page = repository.expired(limit, afterDate, afterId, PAGE);
            for (ContractOffer offer : page) {
                afterDate = offer.createdDate();
                afterId = offer.contractNegotiationId();
                terminated += terminate(offer) ? 1 : 0;
            }
        } while (page.size() == PAGE);
        return terminated;
    }

    boolean terminate(ContractOffer offer) {
        try {
            return offers.terminate(offer);
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .log("Offer timeout could not terminate the offer; it is tried again next round");
            return false;
        }
    }
}
