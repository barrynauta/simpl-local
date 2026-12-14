package eu.europa.ec.simpl.offboarding.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NeighbourCallExceptionTest {

    @Test
    void keepsStatusMessageAndCause() {
        RuntimeException cause = new RuntimeException("timeout");
        NeighbourCallException e = new NeighbourCallException(0, "connect failed", cause);
        assertThat(e.status()).isZero();
        assertThat(e.getMessage()).isEqualTo("connect failed");
        assertThat(e.getCause()).isSameAs(cause);
    }

    @Test
    void notFoundIsStatus404Only() {
        assertThat(new NeighbourCallException(404, "gone", null).notFound()).isTrue();
        assertThat(new NeighbourCallException(400, "bad", null).notFound()).isFalse();
        assertThat(new NeighbourCallException(0, "timeout", null).notFound()).isFalse();
    }

    @Test
    void unavailableCoversTimeoutAndGatewayErrors() {
        assertThat(new NeighbourCallException(0, "timeout", null).unavailable()).isTrue();
        assertThat(new NeighbourCallException(502, "bad gateway", null).unavailable())
                .isTrue();
        assertThat(new NeighbourCallException(503, "unavailable", null).unavailable())
                .isTrue();
        assertThat(new NeighbourCallException(504, "gateway timeout", null).unavailable())
                .isTrue();
        assertThat(new NeighbourCallException(500, "internal", null).unavailable())
                .isFalse();
        assertThat(new NeighbourCallException(404, "not found", null).unavailable())
                .isFalse();
    }
}
