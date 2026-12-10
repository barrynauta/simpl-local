package eu.europa.ec.simpl.offboarding.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.Enums.Result;
import eu.europa.ec.simpl.offboarding.domain.OffboardingRecord;
import eu.europa.ec.simpl.offboarding.service.RecoveryService;
import eu.europa.ec.simpl.offboarding.service.Stores;
import eu.europa.ec.simpl.offboarding.service.Stores.HeldEmail;
import eu.europa.ec.simpl.offboarding.service.Stores.StartEntry;
import eu.europa.ec.simpl.offboarding.support.IntegrationTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class RecoveryIntegrationTest extends IntegrationTest {
    @Autowired
    Stores.Attempts attempts;

    @Autowired
    RecoveryService recovery;

    private StartEntry open(Instant at) {
        StartEntry s = new StartEntry(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "op",
                at,
                "a reason long enough to pass",
                List.of(),
                true,
                null,
                "corr");
        attempts.writeStart(s, new HeldEmail("rep@example.org", "Org"));
        return s;
    }

    @Test
    void everyOpenAttemptGetsItsTurnAndIsRecordedAsRecovered() {
        Instant at = Instant.now().truncatedTo(ChronoUnit.MICROS).minusSeconds(600);
        StartEntry failing = open(at.minusSeconds(10));
        WM.stubFor(get(urlPathEqualTo("/idp/participants/" + failing.participantId() + "/status"))
                .willReturn(aResponse().withStatus(500)));
        StartEntry offboarded = open(at);
        status(offboarded.participantId(), "OFFBOARDED");
        StartEntry interrupted = open(at.plusSeconds(1));
        status(interrupted.participantId(), "OFFBOARDING");
        StartEntry active = open(at.plusSeconds(2));
        status(active.participantId(), "ACTIVE");

        int closed = recovery.runRound();
        assertThat(closed).isGreaterThanOrEqualTo(3);
        OffboardingRecord done =
                attempts.find(offboarded.participantId(), offboarded.id()).orElseThrow();
        assertThat(done.result()).isEqualTo(Result.COMPLETED);
        assertThat(done.recovered()).isTrue();
        OffboardingRecord stopped =
                attempts.find(interrupted.participantId(), interrupted.id()).orElseThrow();
        assertThat(stopped.result()).isEqualTo(Result.INTERRUPTED);
        assertThat(stopped.recovered()).isTrue();
        assertThat(attempts.find(active.participantId(), active.id())).isEmpty();
        assertThat(attempts.find(failing.participantId(), failing.id())).isEmpty();
        assertThat(attempts.openAttempts(Instant.now().plusSeconds(1), 1000))
                .anyMatch(o -> o.start().id().equals(failing.id()));
    }
}
