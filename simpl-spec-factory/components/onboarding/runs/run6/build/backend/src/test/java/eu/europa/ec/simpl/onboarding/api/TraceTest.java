package eu.europa.ec.simpl.onboarding.api;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.onboarding.support.IntegrationTest;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** D30, REG-002: the trace id of an incoming W3C traceparent is the trace id of the call, and is not echoed. */
class TraceTest extends IntegrationTest {

    @Test
    void incomingTraceparentIsUsed() throws Exception {
        String traceId = "4bf92f3577b34da6a3ce929d0e0e4736";
        MvcResult r = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                "/v1/onboardingRequests/00000000-0000-0000-0000-000000000001")
                        .header("Authorization", Tokens.bearer(Tokens.notary()))
                        .header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01"))
                .andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(404);
        assertThat(json.readTree(r.getResponse().getContentAsString())
                        .get("traceId")
                        .asString())
                .isEqualTo(traceId);
        assertThat(r.getResponse().getHeader("traceparent")).isNull();
    }

    @Test
    void aTraceIsCreatedWhenNoneIsSent() throws Exception {
        MvcResult r = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                "/v1/onboardingRequests/00000000-0000-0000-0000-000000000001")
                        .header("Authorization", Tokens.bearer(Tokens.notary())))
                .andReturn();
        assertThat(json.readTree(r.getResponse().getContentAsString())
                        .get("traceId")
                        .asString())
                .matches("[0-9a-f]{32}");
    }
}
