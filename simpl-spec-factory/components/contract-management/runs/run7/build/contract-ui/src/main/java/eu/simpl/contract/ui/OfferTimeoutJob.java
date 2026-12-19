package eu.simpl.contract.ui;

import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.Correlation;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * The offer timeout of D15: every CREATED offer with age at or over OFFER_TIMEOUT is rejected at the Contract Manager
 * first, then the copy becomes TERMINATED. One replica at a time (ShedLock, lock at most 30 s). Keyset paging gives
 * every offer its turn in each round; one that fails stays CREATED and never stops the others.
 */
@Component
public class OfferTimeoutJob {
    static final int PAGE = 50;
    private static final Logger LOG = LoggerFactory.getLogger(OfferTimeoutJob.class);
    private final OfferStore store;
    private final ContractManagerClient manager;
    private final Duration timeout;
    private final MeterRegistry metrics;

    public OfferTimeoutJob(
            OfferStore store,
            ContractManagerClient manager,
            @Value("${app.offer-timeout}") Duration timeout,
            MeterRegistry metrics) {
        this.store = store;
        this.manager = manager;
        this.timeout = timeout;
        this.metrics = metrics;
        metrics.counter("contract_offer_timeouts", "outcome", "terminated");
        metrics.counter("contract_offer_timeouts", "outcome", "failed");
    }

    @Scheduled(cron = "${app.offer-timeout-cron}")
    @SchedulerLock(name = "offer-timeout", lockAtMostFor = "PT30S", lockAtLeastFor = "PT1S")
    public void run() {
        Correlation.set(UUID.randomUUID().toString(), null);
        try {
            runOnce(Times.now());
        } catch (RuntimeException e) {
            LOG.atWarn().addKeyValue("exception", e.getClass().getSimpleName()).log("offer timeout round stopped");
        } finally {
            Correlation.clear();
        }
    }

    /** One round; answers how many offers were terminated. */
    public int runOnce(Instant now) {
        Instant limit = now.minus(timeout);
        Instant afterDate = Instant.EPOCH;
        String afterId = "";
        int done = 0;
        while (true) {
            List<Offer> page = store.timedOut(limit, afterDate, afterId, PAGE);
            for (Offer o : page) {
                done += terminate(o) ? 1 : 0;
            }
            if (page.size() < PAGE) {
                return done;
            }
            Offer last = page.get(page.size() - 1);
            afterDate = last.createdDate();
            afterId = last.contractNegotiationId();
        }
    }

    boolean terminate(Offer o) {
        try {
            int status = manager.decide(o.contractNegotiationId(), false);
            if (status == 200 && store.decide(o.contractNegotiationId(), Offer.Status.TERMINATED, Times.now())) {
                metrics.counter("contract_offer_timeouts", "outcome", "terminated")
                        .increment();
                LOG.atInfo()
                        .addKeyValue("contractNegotiationId", o.contractNegotiationId())
                        .log("offer timed out and terminated");
                return true;
            }
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", o.contractNegotiationId())
                    .addKeyValue("status", status)
                    .log("offer timeout: Contract Manager did not reject; next run tries again");
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", o.contractNegotiationId())
                    .log("offer timeout failed; next run tries again");
        }
        metrics.counter("contract_offer_timeouts", "outcome", "failed").increment();
        return false;
    }
}
