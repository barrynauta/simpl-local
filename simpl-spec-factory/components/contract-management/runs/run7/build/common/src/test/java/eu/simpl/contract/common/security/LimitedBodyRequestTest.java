package eu.simpl.contract.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.contract.common.web.PayloadTooLargeException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class LimitedBodyRequestTest {
    @Test
    void readsUpToTheLimitAndStopsAfter() throws Exception {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setContent(new byte[10]);
        LimitedBodyRequest ok = new LimitedBodyRequest(r, 10);
        assertThat(ok.getInputStream().readAllBytes()).hasSize(10);
        assertThat(ok.getInputStream().isFinished()).isTrue();
        assertThat(ok.getInputStream().isReady()).isTrue();

        MockHttpServletRequest big = new MockHttpServletRequest();
        big.setContent(new byte[11]);
        assertThatThrownBy(
                        () -> new LimitedBodyRequest(big, 10).getInputStream().readAllBytes())
                .isInstanceOf(PayloadTooLargeException.class);
        MockHttpServletRequest single = new MockHttpServletRequest();
        single.setContent(new byte[2]);
        var in = new LimitedBodyRequest(single, 1).getInputStream();
        assertThat(in.read()).isZero();
        assertThatThrownBy(in::read).isInstanceOf(PayloadTooLargeException.class);
    }
}
