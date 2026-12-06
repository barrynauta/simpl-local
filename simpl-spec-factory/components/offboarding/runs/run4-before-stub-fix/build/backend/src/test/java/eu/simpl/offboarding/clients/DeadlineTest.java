package eu.simpl.offboarding.clients;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class DeadlineTest {

    @Test
    void futureDeadline() {
        Deadline d = Deadline.in(Duration.ofSeconds(10));
        assertThat(d.passed()).isFalse();
        assertThat(d.remaining()).isPositive().isLessThanOrEqualTo(Duration.ofSeconds(10));
        assertThat(d.remaining()).isGreaterThan(Duration.ofSeconds(8));
    }

    @Test
    void pastDeadline() {
        Deadline d = Deadline.of(System.nanoTime() - 2_000_000_000L, Duration.ofSeconds(1));
        assertThat(d.passed()).isTrue();
        assertThat(d.remaining()).isEqualTo(Duration.ZERO);
        assertThat(d.cap(Duration.ofSeconds(5))).isEqualTo(Duration.ZERO);
    }

    @Test
    void capTakesTheSmaller() {
        Deadline d = Deadline.in(Duration.ofSeconds(10));
        assertThat(d.cap(Duration.ofSeconds(2))).isEqualTo(Duration.ofSeconds(2));
        assertThat(d.cap(Duration.ofSeconds(60))).isLessThanOrEqualTo(Duration.ofSeconds(10)).isGreaterThan(Duration.ofSeconds(8));
    }

    @Test
    void minusAndOf() {
        long start = 1_000L;
        Deadline d = Deadline.of(start, Duration.ofNanos(500));
        assertThat(d.nanos()).isEqualTo(1_500L);
        assertThat(d.minus(Duration.ofNanos(200)).nanos()).isEqualTo(1_300L);
    }
}
