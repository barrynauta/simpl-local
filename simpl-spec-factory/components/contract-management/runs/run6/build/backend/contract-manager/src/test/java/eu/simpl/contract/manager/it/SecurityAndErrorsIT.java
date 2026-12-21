package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** The error order of D28, problem details, public endpoints, metrics and correlation. */
class SecurityAndErrorsIT extends CmIntegrationTest {

    @Test
    void healthAndContractsArePublic() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.groups[0]").value("liveness"));
        mvc.perform(get(API + "/health")).andExpect(status().isOk());
        mvc.perform(get(API + "/openapi.yaml")).andExpect(status().isOk());
        mvc.perform(get(API + "/asyncapi.yaml")).andExpect(status().isOk());
        mvc.perform(get(API + "/other.yaml")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("contract_validation_results")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("contract_lifecycle_actions")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("contract_connector_notifications")));
    }

    @Test
    void errorOrderAndProblemShape() throws Exception {
        mvc.perform(delete(API + "/agreements/search").with(key(CONNECTOR)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:methodNotAllowed"));
        mvc.perform(delete(API + "/agreements/search")).andExpect(status().isUnauthorized());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(CONNECTOR))
                        .accept(MediaType.TEXT_HTML)
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isNotAcceptable());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(CONNECTOR))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.correlationId").exists());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(CONNECTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(new byte[3 * 1024 * 1024]))
                .andExpect(status().isPayloadTooLarge());
        // D29, D61: a body without a Content-Type answers 415; application/json with a non-JSON body answers 400.
        mvc.perform(post(API + "/agreements/x/search").with(key(CONNECTOR)).content("this is not json"))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(CONNECTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("this is not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:badRequest"));
        mvc.perform(put(API + "/verifications/x")
                        .with(key(CONNECTOR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("this is not json"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(PLAIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        // D60: 403 comes right after 401, before 405, 406, 415 and 400.
        call(post(API + "/usageContracts/x/actions"), reader(), "{\"action\":\"NOPE\"}")
                .andExpect(status().isForbidden());
        mvc.perform(post(API + "/usageContracts/x/actions")
                        .with(reader())
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isForbidden());
        mvc.perform(get(API + "/reporting/contractStatistics")
                        .with(key(CONNECTOR))
                        .accept(MediaType.TEXT_HTML))
                .andExpect(status().isForbidden());
        mvc.perform(delete(API + "/agreements/search").with(key(PLAIN))).andExpect(status().isForbidden());
        mvc.perform(get(API + "/reporting/contractStatistics")
                        .with(key(MONITORING))
                        .accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotAcceptable());
        mvc.perform(post(API + "/agreements/x/search")
                        .with(key(PLAIN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"consumerId\":\"c\",\"assetId\":\"a\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:forbidden"));
        mvc.perform(get(API + "/nothing").with(key(CONNECTOR)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:notFound"));
        mvc.perform(put(API + "/usageContracts/x").with(writer())).andExpect(status().isMethodNotAllowed());
        mvc.perform(put(API + "/contractOffers/x/update").with(key(UI_BACKEND)))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(put(API + "/contractOffers/x/update").with(key(CONNECTOR))).andExpect(status().isForbidden());
    }

    @Test
    void callersAreSeparated() throws Exception {
        call(get(API + "/usageContracts"), key(CONNECTOR), null).andExpect(status().isForbidden());
        call(get(API + "/reporting/contractStatistics"), key(UI_BACKEND), null).andExpect(status().isForbidden());
        // D24, D26, D28: a user token is no API key, so an API key operation answers 401 before validation.
        call(get(API + "/agreements/" + uuid()), writer(), null).andExpect(status().isUnauthorized());
        call(get(API + "/reporting/contractStatistics"), writer(), null).andExpect(status().isUnauthorized());
        call(post(API + "/contractOffers/" + id("c")), writer(), "{}").andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/reporting/contractStatistics").header("Authorization", "Bearer x"))
                .andExpect(status().isUnauthorized());
        // On an API key operation the key decides; a token sent along is not looked at.
        mvc.perform(get(API + "/agreements/" + uuid())
                        .header("Authorization", "Bearer bad")
                        .with(key(CONNECTOR)))
                .andExpect(status().isNotFound());
        // On a user-facing operation an unknown key is 401, a valid key of a service is 403 (D50).
        call(get(API + "/usageContracts"), key("wrong"), null).andExpect(status().isUnauthorized());
    }

    @Test
    void correlationIdIsEchoedOrCreated() throws Exception {
        String given = mvc.perform(
                        get(API + "/usageContracts/x%20y").with(reader()).header("X-Correlation-Id", "abc-1"))
                .andExpect(status().isBadRequest())
                .andReturn()
                .getResponse()
                .getHeader("X-Correlation-Id");
        assertThat(given).isEqualTo("abc-1");
        String created = mvc.perform(
                        get(API + "/usageContracts/x%20y").with(reader()).header("X-Correlation-Id", "bad id!"))
                .andReturn()
                .getResponse()
                .getHeader("X-Correlation-Id");
        assertThat(created).isNotEqualTo("bad id!").hasSize(36);
    }

    @Test
    void outgoingCallsCarryCorrelationAndTraceContext() throws Exception {
        String trace = "4bf92f3577b34da6a3ce929d0e0e4736";
        mvc.perform(post(API + "/agreements/" + id("p") + "/search")
                        .with(key(CONNECTOR))
                        .header("traceparent", "00-" + trace + "-00f067aa0ba902b7-01")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"consumerId\":\"" + CONSUMER + "\",\"assetId\":\"a\"}"))
                .andExpect(status().isOk());
        awaitCalls("connector", "", 1);
        var call = FAKE.calls("connector").get(0);
        assertThat(call.header("X-Correlation-Id")).isNotBlank();
        // Q7: the asynchronous connector notification continues the incoming trace.
        assertThat(call.header("traceparent")).startsWith("00-" + trace + "-");
    }
}
