package eu.simpl.contract.ui.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourResponse;
import eu.simpl.contract.common.SchedulerLock;
import eu.simpl.contract.ui.config.UiProperties;
import eu.simpl.contract.ui.domain.ContractOffer;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.store.OfferRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Offer timeout (D15, SIMPL-35692): rejects every CREATED offer at or over OFFER_TIMEOUT at the Contract Manager and
 * only then sets the copy to TERMINATED. One replica at a time (advisory lock); every candidate gets its turn.
 */
@Component
public class OfferTimeoutJob {

    static final long LOCK_KEY = 4_107_002L;
    static final int PAGE = 100;
    private static final Logger LOG = LoggerFactory.getLogger(OfferTimeoutJob.class);

    private final OfferRepository offers;
    private final OfferService service;
    private final SchedulerLock lock;
    private final UiProperties properties;
    private final Clock clock;

    public OfferTimeoutJob(
            OfferRepository offers, OfferService service, SchedulerLock lock, UiProperties properties, Clock clock) {
        this.offers = offers;
        this.service = service;
        this.lock = lock;
        this.properties = properties;
        this.clock = clock;
    }

    @Scheduled(cron = "${contract.offer-timeout-cron}")
    public void scheduled() {
        lock.runExclusive(LOCK_KEY, this::runRound);
    }

    /** One round over every due offer. */
    public void runRound() {
        Instant limit = clock.instant().minus(properties.offerTimeout());
        Instant afterCreated = Instant.EPOCH;
        String afterId = "";
        List<ContractOffer> page;
        do {
            page = offers.timeoutCandidates(limit, afterCreated, afterId, PAGE);
            for (ContractOffer offer : page) {
                terminate(offer);
            }
            if (!page.isEmpty()) {
                ContractOffer last = page.get(page.size() - 1);
                afterCreated = last.createdDate();
                afterId = last.contractNegotiationId();
            }
        } while (page.size() == PAGE);
    }

    private void terminate(ContractOffer offer) {
        try {
            NeighbourResponse response =
                    service.callManager(offer.contractNegotiationId(), OfferStatus.REJECTED, Neighbour.Mode.BACKGROUND);
            boolean settled = response.status() == 404 || response.status() == 409;
            if (!response.ok() && !settled) {
                LOG.atWarn()
                        .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                        .addKeyValue("managerStatus", response.status())
                        .log("Offer timeout: the Contract Manager refused the reject; the offer stays CREATED");
                return;
            }
            offers.changeStatus(
                    offer.contractNegotiationId(), OfferStatus.CREATED, OfferStatus.TERMINATED, clock.instant());
            LOG.atInfo()
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .log("Offer terminated by the offer timeout");
        } catch (ApiException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .log("Offer timeout: the Contract Manager is unavailable; the next run tries again");
        } catch (RuntimeException e) {
            LOG.atError()
                    .setCause(e)
                    .addKeyValue("contractNegotiationId", offer.contractNegotiationId())
                    .log("Offer timeout failed for this offer; the next run tries again");
        }
    }
}
