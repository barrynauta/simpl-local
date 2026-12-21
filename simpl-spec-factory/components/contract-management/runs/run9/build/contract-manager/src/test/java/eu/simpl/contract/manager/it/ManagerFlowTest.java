package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

import eu.simpl.contract.common.text.Sha256;
import eu.simpl.contract.manager.service.EstablishmentTimeoutJob;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

class ManagerFlowTest extends ManagerTestSupport {

    static final String HTML = "<table><tr><td>Resource</td><td>IT</td></tr></table>";
    static final String HASH = Sha256.hexOfUtf8(HTML);

    @Autowired
    EstablishmentTimeoutJob timeoutJob;

    @BeforeEach
    void ok() throws Exception {
        allOk();
        CLOCK.reset();
    }

    @AfterEach
    void resetClock() {
        CLOCK.reset();
    }

    record Provider(String id, String agreement, String definition, String asset) {}

    ObjectNode createBody(String id, String asset) {
        ObjectNode b = obj();
        b.put("contractNegotiationId", id);
        b.put("assetId", asset);
        b.put("providerId", SELF);
        b.put("consumerId", OTHER);
        b.put("humanReadable", HTML);
        b.put("hash", HASH);
        b.put("resourceName", "IT resource");
        b.put("providerName", "Self");
        b.put("consumerName", "Other");
        b.put("contractOfferId", "offer-1");
        return b;
    }

    ObjectNode subject(String id, String asset, String agreement) {
        ObjectNode s = obj();
        s.put("contractNegotiationId", id);
        s.put("assetId", asset);
        s.put("providerId", SELF);
        s.put("consumerId", OTHER);
        s.put("offerHash", HASH);
        if (agreement != null) {
            s.put("contractAgreementId", agreement);
        }
        return s;
    }

    Provider created() throws Exception {
        String run = uid();
        Provider p = new Provider("p-" + run, UUID.randomUUID().toString(), "def-" + run, "asset-" + run);
        Res r = key(
                "POST",
                "/credentials/agreements/" + p.agreement + "/definitions/" + p.definition + "/create",
                createBody(p.id, p.asset).toString());
        assertThat(r.status()).as(r.body()).isEqualTo(201);
        return p;
    }

    Provider signedProvider() throws Exception {
        Provider p = created();
        Res v = key("PUT", "/verifications/" + p.id, signedVc(subject(p.id, p.asset, null)));
        assertThat(v.status()).as(v.body()).isEqualTo(200);
        waitFor(
                p.id,
                j -> j.path("validation").path("result").asString("").equals("SUCCESS")
                        && j.has("providerSignatureDate"));
        return p;
    }

    Provider activeProvider() throws Exception {
        Provider p = signedProvider();
        Res s = key(
                "PATCH",
                "/agreements/" + p.agreement + "/definitions/" + p.definition + "/status",
                "{\"status\":\"FINALIZED\"}");
        assertThat(s.status()).as(s.body()).isEqualTo(200);
        waitFor(p.id, j -> j.path("lifecycleStatus").asString("").equals("ACTIVE"));
        return p;
    }

    String receivedOffer() throws Exception {
        String id = "c-" + uid();
        ObjectNode offer = obj();
        offer.put("humanReadable", HTML);
        offer.put("hash", HASH);
        offer.put("assetId", "asset-" + id);
        offer.put("providerId", SELF);
        offer.put("consumerId", OTHER);
        offer.put("providerName", "Provider");
        Res r = key("POST", "/contractOffers/" + id, offer.toString());
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        return id;
    }

    // ---------------------------------------------------------------------------------------

    @Test
    void providerAndConsumerEstablishAUsageContract() throws Exception {
        Provider p = created();
        Res check = key(
                "POST",
                "/agreements/" + p.id + "/search",
                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"" + p.asset + "\"}");
        assertThat(check.status()).isEqualTo(200);
        assertThat(check.json().path("activeContractFound").asBoolean()).isFalse();

        Res v = key("PUT", "/verifications/" + p.id, signedVc(subject(p.id, p.asset, null)));
        assertThat(v.status()).isEqualTo(200);
        waitFor(p.id, j -> j.has("providerSignatureDate"));
        assertThat(stubCalled("wallet", c -> true)).isTrue();
        assertThat(stubCalled("vc-issuer", c -> c.path("headers").propertyNames().stream()
                        .anyMatch(h -> h.equalsIgnoreCase("traceparent"))))
                .as("Q7: trace context on outgoing calls")
                .isTrue();

        // Consumer side
        String c = receivedOffer();
        assertThat(UI_CALLS).anyMatch(s -> s.contains("/ui/contractOffers/" + c) && s.contains("it-key-to-ui"));
        Res accept = keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null);
        assertThat(accept.status()).as(accept.body()).isEqualTo(200);
        assertThat(stubCalled("connector", j -> j.path("path").asString("").equals("/signed/" + c + "/true")))
                .isTrue();
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null)
                        .status())
                .isEqualTo(409);
        Res cv = key("PUT", "/verifications/" + c, signedVc(subject(c, "asset-" + c, p.agreement)));
        assertThat(cv.status()).isEqualTo(200);
        waitFor(c, j -> j.path("establishmentStatus").asString("").equals("FINALIZED"));

        // Provider confirmation
        Res fin = key(
                "PATCH",
                "/agreements/" + p.agreement + "/definitions/" + p.definition + "/status",
                "{\"status\":\"FINALIZED\"}");
        assertThat(fin.status()).as(fin.body()).isEqualTo(200);
        JsonNode active =
                waitFor(p.id, j -> j.path("lifecycleStatus").asString("").equals("ACTIVE"));
        assertThat(active.path("availableActions").isArray()).isTrue();

        Res again = key(
                "POST",
                "/agreements/other-" + uid() + "/search",
                "{\"consumerId\":\"" + OTHER + "\",\"assetId\":\"" + p.asset + "\"}");
        assertThat(again.json().path("activeContractFound").asBoolean()).isTrue();

        Res agreement = key("GET", "/agreements/" + p.agreement, null);
        assertThat(agreement.status()).isEqualTo(200);
        assertThat(agreement.json().path("status").asString()).isEqualTo("FINALIZED");
        Res file = key("GET", "/agreements/" + p.agreement + "/file", null);
        assertThat(file.status()).isEqualTo(200);
        assertThat(file.body()).contains("proof");
        Res text = call(
                "GET",
                base() + "/agreements/" + p.agreement + "/file",
                null,
                "X-Api-Key",
                CONNECTOR,
                "Accept",
                "text/plain");
        assertThat(text.headers().first("Content-Type")).startsWith("text/plain");
        assertThat(key("GET", "/agreements/" + UUID.randomUUID(), null).status())
                .isEqualTo(404);
        assertThat(key("GET", "/agreements/" + UUID.randomUUID() + "/file", null)
                        .status())
                .isEqualTo(404);

        Res billing = key("POST", "/agreements/search?page=0&size=5", "{\"providerId\":\"" + SELF + "\"}");
        assertThat(billing.status()).as(billing.body()).isEqualTo(200);
        assertThat(key("POST", "/agreements/search", null).status()).isEqualTo(200);
        assertThat(key("POST", "/agreements/search?size=0", "{}").status()).isEqualTo(400);
        assertThat(key("POST", "/agreements/search?bogus=1", "{}").status()).isEqualTo(400);

        Res stats = keyAs(MONITORING, "GET", "/reporting/contractStatistics", null);
        assertThat(stats.status()).isEqualTo(200);
        assertThat(stats.body()).contains("FINALIZED");

        Res list = user("CONTRACT_READ", "GET", "/usageContracts?size=5&page=0&lifecycleStatus=ACTIVE", null);
        assertThat(list.status()).as(list.body()).isEqualTo(200);
        assertThat(user(
                                "CONTRACT_READ",
                                "GET",
                                "/usageContracts?contractNegotiationId=" + p.id
                                        + "&resourceName=IT%25_&providerName=Self&processStatus=NONE",
                                null)
                        .status())
                .isEqualTo(200);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts?lifecycleStatus=NOPE", null)
                        .status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts?resourceName=a%00b", null)
                        .status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts?page=-1", null).status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts?page=1&page=2", null)
                        .status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts/unknown-id", null)
                        .status())
                .isEqualTo(404);
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts/bad%20id", null)
                        .status())
                .isEqualTo(400);
    }

    @Test
    void createRefusesInvalidInputAndDuplicates() throws Exception {
        String agreement = UUID.randomUUID().toString();
        String path = "/credentials/agreements/" + agreement + "/definitions/def-x/create";
        Res bad = key("POST", path, "{\"contractNegotiationId\":\"bad id\",\"unknown\":1}");
        assertThat(bad.status()).isEqualTo(400);
        assertThat(bad.body()).contains("unknown").contains("assetId").contains("consumerId");
        ObjectNode wrongHash = createBody("p-" + uid(), "a1");
        wrongHash.put("hash", Sha256.hexOfUtf8("other"));
        assertThat(key("POST", path, wrongHash.toString()).status()).isEqualTo(400);
        ObjectNode script = createBody("p-" + uid(), "a1");
        script.put("humanReadable", "<script>x</script>");
        script.put("hash", Sha256.hexOfUtf8("<script>x</script>"));
        assertThat(key("POST", path, script.toString()).status()).isEqualTo(400);
        assertThat(key(
                                "POST",
                                "/credentials/agreements/not-a-uuid/definitions/d/create",
                                createBody("p-x", "a").toString())
                        .status())
                .isEqualTo(400);
        assertThat(key("POST", path, null).status()).isEqualTo(400);
        assertThat(key("POST", path, "[]").status()).isEqualTo(400);
        String id = "p-" + uid();
        assertThat(key("POST", path, createBody(id, "a1").toString()).status()).isEqualTo(201);
        assertThat(key("POST", path, createBody(id, "a1").toString()).status()).isEqualTo(409);
        assertThat(key(
                                "POST",
                                "/credentials/agreements/" + UUID.randomUUID() + "/definitions/def-y/create",
                                createBody(id, "a1").toString())
                        .status())
                .isEqualTo(409);
        assertThat(key("POST", "/agreements/" + id + "/search", "{\"consumerId\":\"x\"}")
                        .status())
                .isEqualTo(400);
        assertThat(key("PATCH", "/agreements/" + agreement + "/definitions/def-x/status", "{\"status\":\"OTHER\"}")
                        .status())
                .isEqualTo(400);
        assertThat(key(
                                "PATCH",
                                "/agreements/" + UUID.randomUUID() + "/definitions/def-x/status",
                                "{\"status\":\"FINALIZED\"}")
                        .status())
                .isEqualTo(404);
        assertThat(key("PATCH", "/agreements/" + agreement + "/definitions/def-x/status", "{\"status\":\"FINALIZED\"}")
                        .status())
                .isEqualTo(409);
        assertThat(key("PUT", "/verifications/" + id, "{\"issuer\":\"x\"}").status())
                .isEqualTo(400);
        assertThat(key("PUT", "/verifications/" + id, "[1]").status()).isEqualTo(400);
        assertThat(key("PUT", "/verifications/unknown-" + uid(), signedVc(subject("x", "a", null)))
                        .status())
                .isEqualTo(404);
        assertThat(key("POST", "/credentials/agreements/" + agreement + "/definitions/def-x/issue", null)
                        .status())
                .isEqualTo(409);
        assertThat(key("POST", "/credentials/agreements/" + UUID.randomUUID() + "/definitions/def-x/issue", "{}")
                        .status())
                .isIn(400, 404);
        assertThat(key("POST", "/credentials/agreements/" + agreement + "/definitions/other/issue", null)
                        .status())
                .isEqualTo(404);
    }

    @Test
    void providerTerminatesBeforeFinalisation() throws Exception {
        Provider p = created();
        Res t = key(
                "PATCH",
                "/agreements/" + p.agreement + "/definitions/" + p.definition + "/status",
                "{\"status\":\"TERMINATED\"}");
        assertThat(t.status()).as(t.body()).isEqualTo(200);
        JsonNode j =
                waitFor(p.id, x -> x.path("establishmentStatus").asString("").equals("TERMINATED"));
        assertThat(j.path("lifecycleStatus").asString()).isEqualTo("TERMINATED");
    }

    @Test
    void untrustedIssuerIsRejectedAndTheConsumerIsEmailed() throws Exception {
        stub("POST", "/participants/__participants", "{\"id\":\"" + OTHER + "\",\"email\":\"consumer@example.test\"}");
        Provider p = created();
        ObjectNode vc = (ObjectNode) MAPPER.readTree(signedVc(subject(p.id, p.asset, null)));
        vc.put("issuer", "did:web:untrusted.test");
        assertThat(key("PUT", "/verifications/" + p.id, vc.toString()).status()).isEqualTo(200);
        JsonNode j = waitFor(
                p.id, x -> x.path("validation").path("result").asString("").equals("REJECTED"));
        assertThat(j.path("validation").path("rejectionReason").asString()).isNotBlank();
        Properties props = new Properties();
        props.put("bootstrap.servers", KAFKA.getBootstrapServers());
        props.put("group.id", "it-" + uid());
        props.put("auto.offset.reset", "earliest");
        try (KafkaConsumer<String, String> consumer =
                new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer())) {
            consumer.subscribe(List.of("notifications"));
            boolean found = false;
            for (int i = 0; i < 30 && !found; i++) {
                for (ConsumerRecord<String, String> r : consumer.poll(Duration.ofMillis(500))) {
                    if (r.value().contains(p.id) && r.headers().lastHeader("ce_id") != null) {
                        found = true;
                    }
                }
            }
            assertThat(found).isTrue();
        }
    }

    @Test
    void invalidSignatureRevokedStatusAndWrongHashAreRejected() throws Exception {
        Provider p = created();
        stub("POST", "/signer/__validationResult", "{\"result\":\"INVALID\"}");
        key("PUT", "/verifications/" + p.id, signedVc(subject(p.id, p.asset, null)));
        waitFor(p.id, x -> x.path("validation").path("result").asString("").equals("REJECTED"));
        stub("POST", "/signer/__validationResult", "{\"result\":\"VALID\"}");

        Provider q = created();
        ObjectNode vc = (ObjectNode) MAPPER.readTree(signedVc(subject(q.id, q.asset, null)));
        stub(
                "POST",
                "/vc-issuer/__credentialStatus",
                "{\"id\":\"" + vc.path("id").asString() + "\",\"status\":\"REVOKED\"}");
        key("PUT", "/verifications/" + q.id, vc.toString());
        waitFor(q.id, x -> x.path("validation").path("result").asString("").equals("REJECTED"));

        Provider r = created();
        ObjectNode wrong = subject(r.id, r.asset, null);
        wrong.put("offerHash", Sha256.hexOfUtf8("different"));
        key("PUT", "/verifications/" + r.id, signedVc(wrong));
        waitFor(r.id, x -> x.path("validation").path("result").asString("").equals("REJECTED"));

        Provider s = created();
        ObjectNode other = subject(s.id, s.asset, null);
        other.put("consumerId", "did:web:someone.else");
        key("PUT", "/verifications/" + s.id, signedVc(other));
        waitFor(
                s.id,
                x -> !x.path("validation").path("result").asString("PENDING").equals("PENDING"));
    }

    @Test
    void neighbourFailuresGiveFailedValidationOr500() throws Exception {
        Provider p = created();
        String pvc = signedVc(subjectWithoutSigner(p));
        mode("signer", "FAIL_500");
        assertThat(key("PUT", "/verifications/" + p.id, pvc).status()).isEqualTo(200);
        JsonNode j = waitFor(
                p.id, x -> x.path("validation").path("result").asString("").equals("FAILED"));
        assertThat(j.path("validation").path("detail").asString()).isNotBlank();
        mode("signer", "OK");

        assertThat(key("PUT", "/verifications/" + p.id, pvc).status()).isEqualTo(200);
        waitFor(p.id, x -> x.has("providerSignatureDate"));

        Provider q = created();
        String qvc = signedVc(subjectWithoutSigner(q));
        mode("vc-issuer", "UNAVAILABLE");
        assertThat(key("PUT", "/verifications/" + q.id, qvc).status()).isEqualTo(200);
        waitFor(
                q.id,
                x -> !x.path("validation").path("result").asString("PENDING").equals("PENDING")
                        || x.path("establishmentStatus").asString("").equals("TERMINATED"));
        mode("vc-issuer", "OK");

        String c = receivedOffer();
        mode("vc-issuer", "FAIL_500");
        Res accept = keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null);
        assertThat(accept.status()).isEqualTo(500);
        mode("vc-issuer", "OK");
        mode("wallet", "FULL");
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null)
                        .status())
                .isEqualTo(500);
        mode("wallet", "CORRUPTED");
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null)
                        .status())
                .isEqualTo(500);
        mode("wallet", "OK");
        mode("connector", "FAIL_500");
        keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null);
        mode("connector", "OK");

        UI_STATUS.set(500);
        String id = "c-" + uid();
        ObjectNode offer = obj();
        offer.put("humanReadable", HTML);
        offer.put("hash", HASH);
        assertThat(key("POST", "/contractOffers/" + id, offer.toString()).status())
                .isEqualTo(500);
        UI_STATUS.set(409);
        assertThat(key("POST", "/contractOffers/" + id, offer.toString()).status())
                .isEqualTo(200);
        assertThat(key("POST", "/contractOffers/" + id, offer.toString()).status())
                .isEqualTo(409);
        UI_STATUS.set(201);
        offer.put("hash", "0".repeat(64));
        assertThat(key("POST", "/contractOffers/x-" + uid(), offer.toString()).status())
                .isEqualTo(400);
        assertThat(key("POST", "/contractOffers/x-" + uid(), "{\"bogus\":1}").status())
                .isEqualTo(400);
    }

    private ObjectNode subjectWithoutSigner(Provider p) {
        return subject(p.id, p.asset, null);
    }

    @Test
    void updateOperationIsNotBuilt() throws Exception {
        Res r = key("PUT", "/contractOffers/c-" + uid() + "/update", "{\"status\":\"SIGNED\"}");
        assertThat(r.status()).as("D37").isEqualTo(405);
        assertThat(r.headers().first("Allow")).isNotBlank();
    }

    @Test
    void consumerRejectsAnOffer() throws Exception {
        String c = receivedOffer();
        Res r = keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/reject", null);
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/reject", null)
                        .status())
                .isEqualTo(409);
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/other", null)
                        .status())
                .isEqualTo(400);
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/none-" + uid() + "/accept", null)
                        .status())
                .isEqualTo(404);
        assertThat(stubCalled("connector", j -> j.path("path").asString("").equals("/signed/" + c + "/false")))
                .isTrue();
    }

    @Test
    void providerIssuesManually() throws Exception {
        Provider p = created();
        // a consumer VC that the stubs validate, then manual issue is a conflict because signing ran
        key("PUT", "/verifications/" + p.id, signedVc(subject(p.id, p.asset, null)));
        waitFor(p.id, j -> j.has("providerSignatureDate"));
        assertThat(key(
                                "POST",
                                "/credentials/agreements/" + p.agreement + "/definitions/" + p.definition + "/issue",
                                null)
                        .status())
                .isEqualTo(409);
    }

    @Test
    void lifecycleActionsAndMessages() throws Exception {
        Provider p = activeProvider();
        String path = "/usageContracts/" + p.id;
        assertThat(user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"SUSPEND\"}")
                        .status())
                .isEqualTo(400);
        assertThat(user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"SUSPEND\",\"reason\":\" \"}")
                        .status())
                .isEqualTo(400);
        assertThat(user(
                                "CONTRACT_WRITE",
                                "POST",
                                path + "/actions",
                                "{\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"x\"}")
                        .status())
                .isEqualTo(409);
        Res s = user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"SUSPEND\",\"reason\":\"audit\"}");
        assertThat(s.status()).as(s.body()).isEqualTo(200);
        assertThat(s.json().path("lifecycleStatus").asString()).isEqualTo("SUSPENDED");
        assertThat(stubCalled("counterparty", j -> j.path("path").asString("").contains(p.id)))
                .isTrue();

        // the Consumer asks for reactivation
        String msg = UUID.randomUUID().toString();
        String body = "{\"messageId\":\"" + msg
                + "\",\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"please\",\"senderId\":\"" + OTHER
                + "\",\"occurredAt\":\"2026-12-20T10:00:00Z\"}";
        Res m = key("POST", path + "/lifecycleMessages", body);
        assertThat(m.status()).as(m.body()).isEqualTo(200);
        assertThat(m.json().path("processStatus").asString()).isEqualTo("REACTIVATION_PENDING");
        assertThat(key("POST", path + "/lifecycleMessages", body).status()).isEqualTo(200);
        assertThat(key(
                                "POST",
                                path + "/lifecycleMessages",
                                "{\"messageId\":\"" + UUID.randomUUID()
                                        + "\",\"action\":\"SUSPEND\",\"reason\":\"x\",\"senderId\":\"did:web:intruder\"}")
                        .status())
                .isEqualTo(403);
        assertThat(key(
                                "POST",
                                path + "/lifecycleMessages",
                                "{\"messageId\":\"" + UUID.randomUUID()
                                        + "\",\"action\":\"SUSPEND\",\"reason\":\"x\",\"senderId\":\"" + OTHER + "\"}")
                        .status())
                .isEqualTo(403);
        assertThat(key(
                                "POST",
                                path + "/lifecycleMessages",
                                "{\"messageId\":\"nope\",\"action\":\"SUSPEND\",\"occurredAt\":\"yesterday\",\"senderId\":\""
                                        + OTHER + "\"}")
                        .status())
                .isEqualTo(400);
        assertThat(key("POST", "/usageContracts/none-" + uid() + "/lifecycleMessages", body)
                        .status())
                .isEqualTo(404);

        Res re = user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"REACTIVATE\"}");
        assertThat(re.status()).as(re.body()).isEqualTo(200);
        assertThat(re.json().path("lifecycleStatus").asString()).isEqualTo("ACTIVE");

        String rr = "{\"messageId\":\"" + UUID.randomUUID()
                + "\",\"action\":\"REQUEST_REVOCATION\",\"reason\":\"no longer\",\"senderId\":\"" + OTHER + "\"}";
        assertThat(key("POST", path + "/lifecycleMessages", rr)
                        .json()
                        .path("processStatus")
                        .asString())
                .isEqualTo("REVOCATION_PENDING");
        JsonNode view = user("CONTRACT_WRITE", "GET", path, null).json();
        assertThat(view.path("lastRequest").path("action").asString()).isEqualTo("REQUEST_REVOCATION");
        assertThat(user(
                                "CONTRACT_WRITE",
                                "POST",
                                path + "/actions",
                                "{\"action\":\"REJECT_REVOCATION\",\"reason\":\"still needed\"}")
                        .status())
                .isEqualTo(200);

        mode("counterparty", "FAIL_500");
        assertThat(user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"TERMINATE\",\"reason\":\"end\"}")
                        .status())
                .isEqualTo(500);
        mode("counterparty", "OK");
        Res t = user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"TERMINATE\",\"reason\":\"end\"}");
        assertThat(t.json().path("lifecycleStatus").asString()).isEqualTo("TERMINATED");
        assertThat(user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"TERMINATE\",\"reason\":\"end\"}")
                        .status())
                .isEqualTo(409);
        assertThat(user(
                                "CONTRACT_WRITE",
                                "POST",
                                "/usageContracts/none-" + uid() + "/actions",
                                "{\"action\":\"TERMINATE\",\"reason\":\"x\"}")
                        .status())
                .isEqualTo(404);
        assertThat(user("CONTRACT_WRITE", "POST", path + "/actions", "{\"action\":\"FLY\"}")
                        .status())
                .isEqualTo(400);
    }

    @Test
    void consentAssertionIsShown() throws Exception {
        Provider p = activeProvider();
        stub(
                "POST",
                "/consent/__consentAssertions",
                "{\"contractNegotiationId\":\"" + p.id + "\",\"consentAssertionId\":\"ca-1\"}");
        JsonNode view =
                user("CONTRACT_READ", "GET", "/usageContracts/" + p.id, null).json();
        assertThat(view.path("consentAssertion").path("consentAssertionId").asString())
                .isEqualTo("ca-1");
        mode("consent", "FAIL_500");
        assertThat(user("CONTRACT_READ", "GET", "/usageContracts/" + p.id, null).status())
                .isIn(200, 500);
        mode("consent", "OK");
    }

    @Test
    void documentsAreTypeCheckedAndStored() throws Exception {
        assertThat(upload("a.txt", "text/plain", "hello world".getBytes(StandardCharsets.UTF_8))
                        .status())
                .isEqualTo(201);
        assertThat(upload("a.pdf", "application/pdf", "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII))
                        .status())
                .isEqualTo(201);
        ByteArrayOutputStream docx = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(docx)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
        }
        assertThat(upload("a.docx", "application/octet-stream", docx.toByteArray())
                        .status())
                .isEqualTo(415);
        Res d = upload(
                "dir/a.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docx.toByteArray());
        assertThat(d.status()).as(d.body()).isEqualTo(201);
        assertThat(d.json().path("hashAlgorithm").asString()).isEqualTo("SHA-256");
        ByteArrayOutputStream zipOnly = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(zipOnly)) {
            zip.putNextEntry(new ZipEntry("x.txt"));
            zip.write("x".getBytes(StandardCharsets.UTF_8));
        }
        assertThat(upload("a.zip", "application/zip", zipOnly.toByteArray()).status())
                .isIn(400, 415);
        assertThat(upload("a.png", "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0})
                        .status())
                .isIn(400, 415);
        assertThat(upload("empty.txt", "text/plain", new byte[0]).status()).isEqualTo(400);
        doThrow(new IllegalStateException("storage down")).when(objectStorage).put(anyString(), any(), anyString());
        assertThat(upload("b.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8))
                        .status())
                .isEqualTo(500);
        String boundary = "B0UNDARY";
        String noFile = "--" + boundary + "\r\nContent-Disposition: form-data; name=\"other\"\r\n\r\nx\r\n--" + boundary
                + "--\r\n";
        Res r = call(
                "POST",
                base() + "/contractClauseDocuments",
                noFile,
                "Authorization",
                "Bearer " + token(List.of("CONTRACT_WRITE")),
                "Content-Type",
                "multipart/form-data; boundary=" + boundary);
        assertThat(r.status()).isEqualTo(400);
    }

    Res upload(String name, String type, byte[] content) throws Exception {
        String boundary = "B0UNDARY";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                        + "\"\r\nContent-Type: " + type + "\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        out.write(content);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder(
                        java.net.URI.create(base() + "/contractClauseDocuments"))
                .header("Authorization", "Bearer " + token(List.of("CONTRACT_WRITE")))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(java.net.http.HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                .build();
        java.net.http.HttpResponse<String> r = HTTP.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
        return new Res(r.statusCode(), r.body(), new HttpHeaders(r.headers()));
    }

    @Test
    void establishmentTimesOut() throws Exception {
        Provider p = created();
        String c = receivedOffer();
        assertThat(keyAs(UI_BACKEND, "PATCH", "/contractOffers/" + c + "/accept", null)
                        .status())
                .isEqualTo(200);
        CLOCK.advance(Duration.ofDays(9));
        timeoutJob.run();
        JsonNode jp =
                waitFor(p.id, x -> x.path("establishmentStatus").asString("").equals("TERMINATED"));
        assertThat(jp.path("lifecycleStatus").asString()).isEqualTo("TERMINATED");
        waitFor(c, x -> x.path("establishmentStatus").asString("").equals("TERMINATED"));
    }

    @Test
    void servesOpenApiMetricsAndHealth() throws Exception {
        Res api = keyAs(MONITORING, "GET", "/openapi.yaml", null);
        assertThat(api.status()).isEqualTo(200);
        assertThat(api.body()).contains("openapi:");
        Res metrics = keyAs(MONITORING, "GET", "http://localhost:" + port + "/actuator/prometheus", null);
        assertThat(metrics.status()).isEqualTo(200);
        assertThat(metrics.body()).contains("contract");
        assertThat(keyAs(PLAIN, "GET", "/openapi.yaml", null).status()).isEqualTo(403);
        assertThat(call("GET", base() + "/health", null).status()).isEqualTo(200);
        assertThat(call("GET", "http://localhost:" + port + "/actuator/health/readiness", null)
                        .status())
                .isEqualTo(200);
    }
}
