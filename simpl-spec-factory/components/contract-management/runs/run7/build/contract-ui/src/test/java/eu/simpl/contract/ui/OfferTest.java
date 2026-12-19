package eu.simpl.contract.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class OfferTest {
    @Test
    void viewCarriesTheFields() {
        Offer o = new Offer(
                "n1",
                "<p>x</p>",
                "h",
                Offer.Status.CREATED,
                0,
                Instant.parse("2026-01-01T00:00:00Z"),
                Instant.parse("2026-01-02T00:00:00Z"));
        assertThat(o.view()).containsEntry("contractNegotiationId", "n1").containsEntry("status", "CREATED");
    }
}
