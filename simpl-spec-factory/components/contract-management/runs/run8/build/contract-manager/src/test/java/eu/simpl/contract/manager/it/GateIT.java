package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** Authentication, authorisation and HTTP error order (D26, D27, D29, D52, D60, D63). */
class GateIT extends AbstractIT {

    private static final String LIST = BASE + "/usageContracts";

    @Test
    void healthAndDocumentsArePublic() {
        Http.Response health = http.get("/health").send();
        assertThat(health.status()).isEqualTo(200);
        assertThat(health.field("status")).isEqualTo("UP");
        assertThat(health.json().has("components")).isFalse();
        assertThat(health.json().get("groups").size()).isEqualTo(2);
        assertThat(health.header("Access-Control-Allow-Origin")).isNull();
        assertThat(http.get(BASE + "/health").send().status()).isEqualTo(200);
        Http.Response openapi = http.get(BASE + "/openapi.yaml").send();
        assertThat(openapi.status()).isEqualTo(200);
        assertThat(openapi.text()).contains("version: 2.0.0");
        assertThat(http.get(BASE + "/asyncapi.yaml").send().text()).contains("eu.simpl.contract.notification.email.v1");
        Http.Response metrics = http.get("/actuator/prometheus").send();
        assertThat(metrics.status()).isEqualTo(200);
        assertThat(metrics.text()).contains("contract_validation_results");
    }

    @Test
    void credentials() {
        Http.Response none = http.get(LIST).send();
        assertThat(none.status()).isEqualTo(401);
        assertThat(none.field("detail")).isEqualTo("Missing or invalid credentials");
        assertThat(none.header("Content-Type")).startsWith("application/problem+json");
        assertThat(none.header("X-Correlation-Id")).isNotBlank();
        assertThat(http.get(LIST).bearer("garbage").send().status()).isEqualTo(401);
        assertThat(http.get(LIST).bearer(TestTokens.expired()).send().status()).isEqualTo(401);
        assertThat(http.get(LIST).bearer(TestTokens.wrongAudience()).send().status())
                .isEqualTo(401);
        assertThat(http.get(LIST).bearer(TestTokens.wrongIssuer()).send().status())
                .isEqualTo(401);
        assertThat(http.get(LIST).bearer(TestTokens.wrongKey()).send().status()).isEqualTo(401);
        assertThat(http.get(LIST).key("wrong").send().status()).isEqualTo(401);
        assertThat(http.get(LIST).header("Authorization", "Basic abc").send().status())
                .isEqualTo(401);
        assertThat(http.get(LIST).bearer(TestTokens.reader()).send().status()).isEqualTo(200);
        assertThat(http.get(LIST).bearer(TestTokens.writer()).send().status()).isEqualTo(200);
        assertThat(http.get(LIST).bearer(TestTokens.noRole()).send().status()).isEqualTo(403);
        // D26: an API key is the wrong kind of credential for a user operation: 401 (OWA-API2).
        assertThat(http.get(LIST).key(CONNECTOR).send().status()).isEqualTo(401);
        assertThat(http.get(LIST).key(PLAIN).send().status()).isEqualTo(401);
        assertThat(http.post(BASE + "/usageContracts/x/actions")
                        .bearer(TestTokens.reader())
                        .json(Map.of("action", "SUSPEND", "reason", "r"))
                        .send()
                        .status())
                .isEqualTo(403);
        assertThat(http.get(BASE + "/reporting/contractStatistics")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(403);
        assertThat(http.get(BASE + "/reporting/contractStatistics")
                        .key(PLAIN)
                        .send()
                        .status())
                .isEqualTo(403);
        // D26: a bearer token is the wrong kind of credential for a service operation: 401.
        assertThat(http.get(BASE + "/reporting/contractStatistics")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(401);
        assertThat(http.post(BASE + "/agreements/search")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(401);
        assertThat(http.patch(BASE + "/contractOffers/x/accept")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(403);
        assertThat(http.post(BASE + "/agreements/search").key(UI_BACKEND).send().status())
                .isEqualTo(403);
        assertThat(http.post(BASE + "/correlation")
                        .key(CONNECTOR)
                        .header("X-Correlation-Id", "abc-123")
                        .send()
                        .header("X-Correlation-Id"))
                .isEqualTo("abc-123");
    }

    @Test
    void httpErrorOrder() {
        assertThat(http.get(BASE + "/nothing/here").key(CONNECTOR).send().status())
                .isEqualTo(404);
        Http.Response notAllowed =
                http.call("DELETE", LIST).bearer(TestTokens.writer()).send();
        assertThat(notAllowed.status()).isEqualTo(405);
        assertThat(notAllowed.header("Allow")).contains("GET");
        assertThat(http.put(BASE + "/contractOffers/x/update")
                        .key(UI_BACKEND)
                        .json(Map.of())
                        .send()
                        .status())
                .isEqualTo(405);
        assertThat(http.get(BASE + "/agreements/search").key(CONNECTOR).send().status())
                .isEqualTo(400);
        assertThat(http.call("DELETE", BASE + "/agreements/search")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(405);
        assertThat(http.get(LIST)
                        .bearer(TestTokens.writer())
                        .header("Accept", "application/xml")
                        .send()
                        .status())
                .isEqualTo(406);
        assertThat(http.post(BASE + "/usageContracts/x/actions")
                        .bearer(TestTokens.writer())
                        .raw("text/plain", "x".getBytes())
                        .send()
                        .status())
                .isEqualTo(415);
        assertThat(http.post(BASE + "/usageContracts/x/actions")
                        .bearer(TestTokens.writer())
                        .raw(null, "{}".getBytes())
                        .send()
                        .status())
                .isEqualTo(415);
        assertThat(http.post(BASE + "/usageContracts/x/actions")
                        .bearer(TestTokens.writer())
                        .raw("application/json", new byte[3 * 1024 * 1024])
                        .send()
                        .status())
                .isEqualTo(413);
        assertThat(http.post(BASE + "/usageContracts/x/actions")
                        .bearer(TestTokens.writer())
                        .json("{bad")
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?unknown=1")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?page=1&page=2")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?size=101")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?page=-1")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?=false").bearer(TestTokens.writer()).send().status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?&page=0")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(200);
        assertThat(http.get(LIST + "?page=x").bearer(TestTokens.writer()).send().status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/usageContracts/" + "a".repeat(200))
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/usageContracts/" + newId())
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(http.get(BASE + "/agreements/not-a-uuid")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(BASE + "/agreements/" + java.util.UUID.randomUUID())
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(http.get(BASE + "/agreements/" + java.util.UUID.randomUUID() + "/file")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(404);
    }

    @Test
    void lifecycleStatusFilterMustBeKnown() {
        assertThat(http.get(LIST + "?lifecycleStatus=NOPE")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?resourceName=a%00b")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?providerName=%C3%98%00")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.post(BASE + "/agreements/" + newId() + "/search")
                        .key(CONNECTOR)
                        .json(Map.of("consumerId", OTHER, "assetId", "a\u0000"))
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?processStatus=NOPE")
                        .bearer(TestTokens.writer())
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.get(LIST + "?lifecycleStatus=ACTIVE&processStatus=NONE&resourceName=x&providerName=y"
                                + "&contractNegotiationId=z&page=0&size=5")
                        .bearer(TestTokens.reader())
                        .send()
                        .status())
                .isEqualTo(200);
    }
}
