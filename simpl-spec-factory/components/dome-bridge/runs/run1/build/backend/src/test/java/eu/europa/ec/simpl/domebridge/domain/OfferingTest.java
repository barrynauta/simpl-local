package eu.europa.ec.simpl.domebridge.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class OfferingTest {

    private static final Instant BEFORE = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-22T00:00:00Z");

    private static Offering in(OfferingState state, String domeOfferingId, boolean uncertain) {
        return new Offering("svc-1", "1.0", state, "sandbox", domeOfferingId, uncertain, "old reason", 3, BEFORE);
    }

    private static Offering in(OfferingState state) {
        return in(state, "po-1", false);
    }

    @ParameterizedTest
    @CsvSource({
        "PUBLISHING,true,false,false",
        "PUBLISHED,true,true,true",
        "ALIGNING,true,false,false",
        "WITHDRAWING,true,false,false",
        "FAILED,false,false,true",
        "WITHDRAWN,false,false,false"
    })
    @DisplayName("Table 3.3: what each state allows")
    void table(OfferingState state, boolean answersRepeat, boolean alignable, boolean withdrawable) {
        Offering offering = in(state);
        assertThat(offering.answersPublishOf("1.0")).isEqualTo(answersRepeat);
        if (answersRepeat) {
            assertInvalidState(() -> offering.answersPublishOf("1.1"));
        } else {
            assertThat(offering.answersPublishOf("1.1")).isFalse();
        }
        if (alignable) {
            assertThat(offering.align("1.1", NOW))
                    .isEqualTo(new Offering(
                            "svc-1", "1.1", OfferingState.ALIGNING, "sandbox", "po-1", false, null, 0, NOW));
        } else {
            assertInvalidState(() -> offering.align("1.1", NOW));
        }
        if (withdrawable) {
            assertThat(in(state, null, true).withdraw(NOW))
                    .isEqualTo(new Offering(
                            "svc-1", "1.0", OfferingState.WITHDRAWING, "sandbox", null, true, null, 0, NOW));
        } else {
            assertInvalidState(() -> offering.withdraw(NOW));
        }
    }

    private static void assertInvalidState(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOfSatisfying(
                        ProblemException.class, e -> assertThat(e.type()).isEqualTo(ProblemType.INVALID_STATE))
                .hasMessageContaining("offering record");
    }

    @ParameterizedTest
    @EnumSource(OfferingState.class)
    @DisplayName("DOME-14: which states mean that work is going on")
    void inWork(OfferingState state) {
        assertThat(state.isInWork()).isEqualTo(state.name().endsWith("ING"));
    }

    @Test
    @DisplayName("A12, A13: a new attempt keeps a live DOME offering and lets a retired one go")
    void publishAgain() {
        Offering live = in(OfferingState.FAILED).publishAgain("1.1", "other", NOW);
        assertThat(live)
                .isEqualTo(
                        new Offering("svc-1", "1.1", OfferingState.PUBLISHING, "other", "po-1", false, null, 0, NOW));
        assertThat(in(OfferingState.FAILED, null, true)
                        .publishAgain("1.0", "sandbox", NOW)
                        .createUncertain())
                .isTrue();
        Offering retired = in(OfferingState.WITHDRAWN, "po-1", true).publishAgain("1.0", "sandbox", NOW);
        assertThat(retired.domeOfferingId()).isNull();
        assertThat(retired.createUncertain()).isFalse();
    }

    @Test
    @DisplayName("DOME-R18: how work ends")
    void ends() {
        assertThat(Offering.publish("svc-1", "1.0", "sandbox", NOW))
                .isEqualTo(
                        new Offering("svc-1", "1.0", OfferingState.PUBLISHING, "sandbox", null, false, null, 0, NOW));
        assertThat(in(OfferingState.PUBLISHING, null, true).succeed(OfferingState.PUBLISHED, "po-2", NOW))
                .isEqualTo(
                        new Offering("svc-1", "1.0", OfferingState.PUBLISHED, "sandbox", "po-2", false, null, 3, NOW));
        assertThat(in(OfferingState.ALIGNING).fail("new reason", true, NOW))
                .isEqualTo(new Offering(
                        "svc-1", "1.0", OfferingState.FAILED, "sandbox", "po-1", true, "new reason", 3, NOW));
    }

    @Test
    @DisplayName("AD-07: progress of a try")
    void progress() {
        Offering offering = in(OfferingState.PUBLISHING, null, true);
        assertThat(offering.withDomeOfferingId("po-3").domeOfferingId()).isEqualTo("po-3");
        assertThat(offering.withDomeOfferingId("po-3").createUncertain()).isFalse();
        assertThat(offering.withCreateUncertain(false).createUncertain()).isFalse();
        assertThat(offering.withCreateUncertain(true).createUncertain()).isTrue();
        assertThat(offering.withAttempts(7).attempts()).isEqualTo(7);
    }
}
