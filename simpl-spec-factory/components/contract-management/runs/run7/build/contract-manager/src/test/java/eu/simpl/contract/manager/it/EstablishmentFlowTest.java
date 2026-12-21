package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.testing.StubServer;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** BP07 on both sides: D6, D11 to D14, D16, D18, D19, D33, D38 to D42, D46, D54. */
class EstablishmentFlowTest extends IntegrationBase {

    @Test
    void existenceCheckRegistersInitiatedAndNotifiesTheConnector() {
        String pn = id();
        Resp r = connector(
                "POST",
                "/agreements/" + pn + "/search",
                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"a-" + pn + "\"}");
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.json().get("activeContractFound").asBoolean()).isFalse();
        JsonNode d = details(pn);
        assertThat(d.get("establishmentStatus").asString()).isEqualTo("INITIATED");
        assertThat(d.get("side").asString()).isEqualTo("PROVIDER");
        assertThat(d.get("lifecycleStatus").asString()).isEqualTo("PENDING");
        StubServer.Call n = awaitCalls("/connector/notifications/" + pn, 1).get(0);
        assertThat(n.body()).contains("EXISTENCE_CHECK_COMPLETED", "\"activeContractFound\":false");
        assertThat(n.header("X-Correlation-Id"))
                .isEqualTo(r.raw().headers().firstValue("X-Correlation-Id").orElseThrow());
        assertThat(connector(
                                "POST",
                                "/agreements/" + pn + "/search",
                                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"a-" + pn + "\"}")
                        .status())
                .isEqualTo(200);
    }

    @Test
    void existenceCheckFindsAnActiveUsageContractAndTerminates() {
        String[] active = providerActive();
        String pn = id();
        Resp r = connector(
                "POST",
                "/agreements/" + pn + "/search",
                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"" + active[3] + "\"}");
        assertThat(r.json().get("activeContractFound").asBoolean()).isTrue();
        assertThat(r.text("contractAgreementId")).isEqualTo(active[1]);
        assertThat(r.text("contractDefinitionId")).isEqualTo(active[2]);
        assertThat(details(pn).get("establishmentStatus").asString()).isEqualTo("TERMINATED");
        assertThat(details(pn).get("lifecycleStatus").asString()).isEqualTo("TERMINATED");
    }

    @Test
    void existenceCheckValidation() {
        assertThat(connector("POST", "/agreements/x1/search", "{\"assetId\":\"a\"}")
                        .status())
                .isEqualTo(400);
        assertThat(connector("POST", "/agreements/x1/search", "{\"consumerId\":\"c\",\"assetId\":\"a\",\"extra\":1}")
                        .status())
                .isEqualTo(400);
        assertThat(connector("POST", "/agreements/x.1/search", "{\"consumerId\":\"c\",\"assetId\":\"a\"}")
                        .status())
                .isEqualTo(400);
        assertThat(connector("POST", "/agreements/x1/search", "{bad").status()).isEqualTo(400);
        assertThat(send("POST", "/contract/v1/agreements/x1/search", "{}", "X-Api-Key", KEY)
                        .status())
                .isEqualTo(415);
        assertThat(writer("GET", "/usageContracts/x1", null).status()).isEqualTo(404);
    }

    @Test
    void createSendsTheOfferAndRefusesDuplicates() {
        String[] p = providerCreated();
        JsonNode d = details(p[0]);
        assertThat(d.get("establishmentStatus").asString()).isEqualTo("CREATED");
        assertThat(d.get("contractAgreementId").asString()).isEqualTo(p[1]);
        assertThat(d.get("resourceDescriptionId").asString()).isEqualTo(p[3]);
        assertThat(d.get("resourceName").asString()).isEqualTo("Weather data");
        StubServer.Call n = awaitCalls("/connector/notifications/" + p[0], 1).get(0);
        assertThat(n.body()).contains("OFFER_CREATED", HASH, p[2], "\"humanReadable\"");
        Resp again = connector(
                "POST", "/credentials/agreements/" + p[1] + "/definitions/" + p[2] + "/create", createBody(id(), "a"));
        assertThat(again.status()).isEqualTo(409);
        assertThat(again.type()).isEqualTo("urn:problem-type:simpl:conflict");
        Resp past =
                connector("POST", "/credentials/agreements/" + id() + "/definitions/d/create", createBody(p[0], "a"));
        assertThat(past.status()).isEqualTo(409);
    }

    @Test
    void createMovesAnInitiatedRecordAndValidatesItsBody() {
        String pn = id();
        connector("POST", "/agreements/" + pn + "/search", "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"a1\"}");
        assertThat(connector("POST", "/credentials/agreements/" + id() + "/definitions/d1/create", createBody(pn, "a1"))
                        .status())
                .isEqualTo(201);
        assertThat(details(pn).get("establishmentStatus").asString()).isEqualTo("CREATED");
        String wrongHash = createBody(id(), "a").replace(HASH, "0".repeat(64));
        Resp bad = connector("POST", "/credentials/agreements/" + id() + "/definitions/d/create", wrongHash);
        assertThat(bad.status()).isEqualTo(400);
        assertThat(bad.body()).contains("\"field\":\"hash\"");
        String script =
                "{\"contractNegotiationId\":\"n1\",\"assetId\":\"a\",\"providerId\":\"p\",\"consumerId\":\"c\",\"humanReadable\":\"<script>x</script>\",\"hash\":\""
                        + "a".repeat(64) + "\"}";
        assertThat(connector("POST", "/credentials/agreements/" + id() + "/definitions/d/create", script)
                        .body())
                .contains("humanReadable");
        assertThat(connector("POST", "/credentials/agreements/not-uuid/definitions/d/create", createBody(id(), "a"))
                        .status())
                .isEqualTo(400);
        assertThat(connector(
                                "POST",
                                "/credentials/agreements/" + id() + "/definitions/d.d/create",
                                createBody(id(), "a"))
                        .status())
                .isEqualTo(400);
        assertThat(connector("POST", "/credentials/agreements/" + id() + "/definitions/d/create", "{}")
                        .json()
                        .get("errors")
                        .size())
                .isGreaterThanOrEqualTo(6);
    }

    @Test
    void offerReceiptCallsTheUiBackendFirst() {
        String[] c = consumerOffer();
        StubServer.Call ui = STUB.calls("/ui/contractOffers/" + c[0]).get(0);
        assertThat(ui.header("X-Api-Key")).isEqualTo("it-ui-key");
        assertThat(ui.body()).contains(HASH);
        JsonNode d = details(c[0]);
        assertThat(d.get("side").asString()).isEqualTo("CONSUMER");
        assertThat(d.get("offerStatus").asString()).isEqualTo("CREATED");
        assertThat(d.get("lifecycleStatus").asString()).isEqualTo("PENDING");
        assertThat(d.get("availableActions").toString()).contains("ACCEPT_OFFER", "REJECT_OFFER");
        assertThat(connector("POST", "/contractOffers/" + c[0], offerBody("a", id()))
                        .status())
                .isEqualTo(409);
    }

    @Test
    void offerReceiptFailuresStoreNothing() {
        String cn = id();
        STUB.on("POST", "/ui/contractOffers/" + cn, 500, "{}");
        assertThat(connector("POST", "/contractOffers/" + cn, offerBody("a", id()))
                        .status())
                .isEqualTo(500);
        assertThat(writer("GET", "/usageContracts/" + cn, null).status()).isEqualTo(404);
        String cn2 = id();
        STUB.on("POST", "/ui/contractOffers/" + cn2, 409, "{}");
        assertThat(connector("POST", "/contractOffers/" + cn2, offerBody("a", id()))
                        .status())
                .isEqualTo(409);
        String cn3 = id();
        STUB.on("POST", "/ui/contractOffers/" + cn3, 400, "{}");
        assertThat(connector("POST", "/contractOffers/" + cn3, offerBody("a", id()))
                        .status())
                .isEqualTo(500);
        assertThat(connector(
                                "POST",
                                "/contractOffers/" + id(),
                                "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"status\":\"APPROVED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(connector(
                                "POST",
                                "/contractOffers/" + id(),
                                "{\"humanReadable\":\"" + HR + "\",\"hash\":\"" + HASH + "\",\"status\":1}")
                        .status())
                .isEqualTo(400);
        assertThat(connector("POST", "/contractOffers/" + id(), "{\"humanReadable\":\"" + HR + "\",\"hash\":\"ABC\"}")
                        .status())
                .isEqualTo(400);
        String big = "{\"humanReadable\":\"" + "a".repeat(1024 * 1024 + 1) + "\",\"hash\":\"" + HASH + "\"}";
        assertThat(connector("POST", "/contractOffers/" + id(), big).status()).isEqualTo(400);
    }

    @Test
    void acceptSignsStoresAndCallsTheConnector() {
        String[] c = consumerAccepted();
        JsonNode d = details(c[0]);
        assertThat(d.get("offerStatus").asString()).isEqualTo("ACCEPTED");
        assertThat(d.get("processStatus").asString()).isEqualTo("ACCEPTED");
        assertThat(d.get("establishmentStatus").asString()).isEqualTo("FINALIZING");
        assertThat(d.has("consumerSignatureDate")).isTrue();
        assertThat(STUB.calls("/vc-issuer/credentials")).isNotEmpty();
        assertThat(STUB.calls("/signer/signatures")).isNotEmpty();
        assertThat(STUB.calls("/wallet/credentials").get(0).body()).contains(c[0], "proof");
        assertThat(STUB.calls("/connector/signed/" + c[0] + "/true")).hasSize(1);
        StubServer.Call signed =
                awaitCalls("/connector/notifications/" + c[0], 1).get(0);
        assertThat(signed.body()).contains("USAGE_CONTRACT_OFFER_SIGNED", "credential");
        Resp again = send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY);
        assertThat(again.status()).isEqualTo(409);
    }

    @Test
    void acceptFailureRecordsNothingAndAllowsARetry() {
        String[] c = consumerOffer();
        STUB.on("POST", "/wallet/credentials", 507, "{}");
        Resp r = send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY);
        assertThat(r.status()).isEqualTo(500);
        assertThat(r.text("detail")).isEqualTo("Secure storage location is full");
        assertThat(details(c[0]).get("offerStatus").asString()).isEqualTo("CREATED");
        assertThat(STUB.calls("/connector/signed/.*")).isEmpty();
        STUB.on("POST", "/wallet/credentials", 503, "{}");
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .text("detail"))
                .isEqualTo("Secure storage location unavailable");
        STUB.on("POST", "/wallet/credentials", 500, "{\"x\":1}");
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .text("detail"))
                .isEqualTo("Secure storage location is corrupted");
        STUB.on("POST", "/wallet/credentials", 400, "{}");
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .text("detail"))
                .isEqualTo("Secure storage location is corrupted");
        STUB.on("POST", "/wallet/credentials", c2 -> new StubServer.Reply(201, "{}", 1500));
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .text("detail"))
                .isEqualTo("Secure storage location unavailable");
        STUB.on("POST", "/wallet/credentials", 201, "{}");
        STUB.on("POST", "/connector/signed/.+/(true|false)", 503, "{}");
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(500);
        STUB.on("POST", "/connector/signed/.+/(true|false)", 200, "{}");
        sleep(2100);
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(200);
    }

    @Test
    void rejectTerminatesAndRunningDecisionGives409() {
        String[] c = consumerOffer();
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + c[0] + "/reject", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(200);
        JsonNode d = details(c[0]);
        assertThat(d.get("offerStatus").asString()).isEqualTo("REJECTED");
        assertThat(d.get("lifecycleStatus").asString()).isEqualTo("TERMINATED");
        assertThat(d.get("processStatus").asString()).isEqualTo("NONE");
        assertThat(STUB.calls("/connector/signed/" + c[0] + "/false")).hasSize(1);
        String[] m = consumerOffer();
        jdbc.sql("UPDATE usage_contract SET decision_started_at = :t WHERE contract_negotiation_id = :id")
                .param("t", Timestamp.from(Instant.now()))
                .param("id", m[0])
                .update();
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + m[0] + "/reject", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(409);
        jdbc.sql("UPDATE usage_contract SET decision_started_at = :t WHERE contract_negotiation_id = :id")
                .param("t", Timestamp.from(Instant.now().minusSeconds(120)))
                .param("id", m[0])
                .update();
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + m[0] + "/reject", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(200);
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + id() + "/reject", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(404);
        assertThat(send("PATCH", "/contract/v1/contractOffers/x/approve", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(400);
        String[] p = providerCreated();
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + p[0] + "/accept", null, "X-Api-Key", UI_KEY)
                        .status())
                .isEqualTo(409);
        assertThat(send("PATCH", "/contract/v1/contractOffers/" + p[0] + "/accept", null, "X-Api-Key", KEY)
                        .status())
                .isEqualTo(403);
    }

    @Test
    void fullEstablishmentOnBothSides() {
        String[] p = providerSigned();
        JsonNode pd = details(p[0]);
        assertThat(pd.get("validation").get("result").asString()).isEqualTo("SUCCESS");
        assertThat(pd.get("establishmentStatus").asString()).isEqualTo("FINALIZING");
        assertThat(pd.get("lifecycleStatus").asString()).isEqualTo("PENDING");
        assertThat(pd.has("expirationDate")).isTrue();
        assertThat(awaitCalls("/connector/notifications/" + p[0], 2).stream()
                        .map(StubServer.Call::body)
                        .toList()
                        .toString())
                .contains("USAGE_CONTRACT_SIGNED");
        Resp file = connector("GET", "/agreements/" + p[1] + "/file", null);
        assertThat(file.status()).isEqualTo(200);
        assertThat(file.raw().headers().firstValue("Content-Type").orElseThrow())
                .startsWith("application/json");
        assertThat(file.body()).contains("proof", p[1]);
        Resp text = send(
                "GET", "/contract/v1/agreements/" + p[1] + "/file", null, "X-Api-Key", KEY, "Accept", "text/plain");
        assertThat(text.raw().headers().firstValue("Content-Type").orElseThrow())
                .startsWith("text/plain");
        assertThat(connector("POST", "/credentials/agreements/" + p[1] + "/definitions/" + p[2] + "/issue", null)
                        .status())
                .isEqualTo(409);

        Resp fin = connector(
                "PATCH", "/agreements/" + p[1] + "/definitions/" + p[2] + "/status", "{\"status\":\"FINALIZED\"}");
        assertThat(fin.status()).isEqualTo(200);
        assertThat(fin.text("status")).isEqualTo("FINALIZED");
        assertThat(connector(
                                "PATCH",
                                "/agreements/" + p[1] + "/definitions/" + p[2] + "/status",
                                "{\"status\":\"FINALIZED\"}")
                        .status())
                .isEqualTo(200);
        assertThat(connector(
                                "PATCH",
                                "/agreements/" + p[1] + "/definitions/" + p[2] + "/status",
                                "{\"status\":\"TERMINATED\"}")
                        .status())
                .isEqualTo(409);
        Resp agreement = connector("GET", "/agreements/" + p[1], null);
        assertThat(agreement.text("status")).isEqualTo("FINALIZED");
        assertThat(agreement.text("lifecycleStatus")).isEqualTo("ACTIVE");
        assertThat(agreement.text("providerSignatureDate")).endsWith("Z");

        String[] c = consumerActive();
        JsonNode cd = details(c[0]);
        assertThat(cd.get("lifecycleStatus").asString()).isEqualTo("ACTIVE");
        assertThat(cd.get("processStatus").asString()).isEqualTo("NONE");
        assertThat(STUB.calls("/wallet/credentials").size()).isGreaterThanOrEqualTo(3);
        assertThat(awaitCalls("/connector/notifications/" + c[0], 2).stream()
                        .map(StubServer.Call::body)
                        .toList()
                        .toString())
                .contains("USAGE_CONTRACT_CONFIRMED");
        assertThat(connector("PATCH", "/agreements/" + c[1] + "/definitions/d/status", "{\"status\":\"FINALIZED\"}")
                        .status())
                .isEqualTo(200);

        Resp billing = connector("POST", "/agreements/search?page=0&size=100", "{\"assetId\":\"" + p[3] + "\"}");
        assertThat(billing.json().get("items").get(0).get("contractAgreementId").asString())
                .isEqualTo(p[1]);
        assertThat(billing.json().get("totalItems").asInt()).isEqualTo(1);
        assertThat(connector("POST", "/agreements/search", null).status()).isEqualTo(200);
        assertThat(connector("POST", "/agreements/search?size=101", "{}").status())
                .isEqualTo(400);
        assertThat(connector("POST", "/agreements/search", "{\"x\":1}").status())
                .isEqualTo(400);
    }

    @Test
    void manualIssueSignsWhenAutomaticSigningFailed() {
        STUB.on("POST", "/signer/signatures", 500, "{}");
        String[] p = providerCreated();
        connector(
                "PUT",
                "/verifications/" + p[0],
                vc(p[0], p[3], SELF, OTHER, HASH, null).toString());
        await(
                p[0],
                d -> d.has("validation")
                        && "SUCCESS".equals(d.get("validation").get("result").asString()));
        sleep(1500);
        assertThat(details(p[0]).has("providerSignatureDate")).isFalse();
        Resp failing = connector("POST", "/credentials/agreements/" + p[1] + "/definitions/" + p[2] + "/issue", null);
        assertThat(failing.status()).isEqualTo(500);
        STUB.on(
                "POST",
                "/signer/signatures",
                c -> StubServer.Reply.json(200, signVc(M.readTree(c.body())).toString()));
        sleep(2100);
        Resp ok = connector(
                "POST", "/credentials/agreements/" + p[1] + "/definitions/" + p[2] + "/issue", createBody(p[0], p[3]));
        assertThat(ok.status()).as(ok.body()).isEqualTo(201);
        assertThat(ok.text("status")).isEqualTo("FINALIZING");
        assertThat(details(p[0]).has("providerSignatureDate")).isTrue();
        assertThat(connector("POST", "/credentials/agreements/" + id() + "/definitions/d/issue", null)
                        .status())
                .isEqualTo(404);
        assertThat(connector("POST", "/credentials/agreements/" + p[1] + "/definitions/d/issue", "{\"a\":1}")
                        .status())
                .isEqualTo(400);
    }

    @Test
    void statusChangesAndTheirConflicts() {
        String[] p = providerCreated();
        assertThat(connector(
                                "PATCH",
                                "/agreements/" + p[1] + "/definitions/" + p[2] + "/status",
                                "{\"status\":\"FINALIZED\"}")
                        .status())
                .isEqualTo(409);
        Resp t = connector(
                "PATCH", "/agreements/" + p[1] + "/definitions/" + p[2] + "/status", "{\"status\":\"TERMINATED\"}");
        assertThat(t.text("status")).isEqualTo("TERMINATED");
        assertThat(connector(
                                "PATCH",
                                "/agreements/" + p[1] + "/definitions/" + p[2] + "/status",
                                "{\"status\":\"TERMINATED\"}")
                        .status())
                .isEqualTo(409);
        assertThat(connector("PATCH", "/agreements/" + id() + "/definitions/d/status", "{\"status\":\"TERMINATED\"}")
                        .status())
                .isEqualTo(404);
        assertThat(connector("PATCH", "/agreements/" + id() + "/definitions/d/status", "{\"status\":\"CREATED\"}")
                        .status())
                .isEqualTo(400);
        assertThat(connector("GET", "/agreements/" + id(), null).status()).isEqualTo(404);
        assertThat(connector("GET", "/agreements/" + p[1] + "/file", null).status())
                .isEqualTo(404);
    }

    @Test
    void verificationRules() {
        String[] p = providerCreated();
        String vc = vc(p[0], p[3], SELF, OTHER, HASH, null).toString();
        assertThat(connector("PUT", "/verifications/" + id(), vc).status()).isEqualTo(404);
        assertThat(connector("PUT", "/verifications/" + p[0], "{\"type\":\"x\"}")
                        .json()
                        .get("errors")
                        .size())
                .isEqualTo(3);
        assertThat(connector("PUT", "/verifications/" + p[0], vc).status()).isEqualTo(200);
        assertThat(connector("PUT", "/verifications/" + p[0], vc).status()).isEqualTo(409);
        String[] c = consumerOffer();
        assertThat(connector("PUT", "/verifications/" + c[0], vc).status()).isEqualTo(409);
        List<StubServer.Call> none = STUB.calls("/nothing");
        assertThat(none).isEmpty();
    }
}
