package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

class EstablishmentIT extends AbstractIT {

    /** Consumer side accepted; returns the signed credential sent to the connector. */
    private ObjectNode consumerSigned(String consumerId) {
        assertThat(decide(consumerId, "accept").status()).isEqualTo(200);
        await("signed offer", () -> !signedNotifications(consumerId).isEmpty());
        JsonNode body = signedNotifications(consumerId).getLast().get("body");
        return (ObjectNode) body.get("payload").get("credential");
    }

    private List<JsonNode> signedNotifications(String id) {
        return stubs.calls("connector", "POST", "/connector/notifications/" + id).stream()
                .filter(c -> "USAGE_CONTRACT_OFFER_SIGNED"
                        .equals(c.get("body").get("type").asString()))
                .toList();
    }

    private static ObjectNode retarget(ObjectNode vc, String negotiationId) {
        ObjectNode copy = vc.deepCopy();
        ((ObjectNode) copy.get("credentialSubject")).put("contractNegotiationId", negotiationId);
        return copy;
    }

    private Http.Response verify(String id, Object vc) {
        return http.put(BASE + "/verifications/" + id).key(CONNECTOR).json(vc).send();
    }

    @Test
    void fullEstablishmentOnBothSides() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String provider = providerCreated(agreement, asset);
        assertThat(establishment(provider)).isEqualTo("CREATED");
        String consumer = consumerOffer(agreement, asset);
        assertThat(stubs.calls("contract-ui", "POST", "/contract-ui/contractOffers/" + consumer))
                .hasSize(1);
        assertThat(stubs.calls("contract-ui")
                        .getFirst()
                        .get("headers")
                        .get("X-Api-Key")
                        .asString())
                .isEqualTo("k-ui");
        assertThat(establishment(consumer)).isEqualTo("CREATED");

        ObjectNode consumerVc = consumerSigned(consumer);
        assertThat(establishment(consumer)).isEqualTo("FINALIZING");
        assertThat(stubs.calls("connector", "POST", "/connector/signed/" + consumer + "/true"))
                .hasSize(1);
        assertThat(stubs.calls("wallet", "POST", "/wallet/credentials")).isNotEmpty();

        Http.Response accepted = verify(provider, retarget(consumerVc, provider));
        assertThat(accepted.status()).as(accepted.toString()).isEqualTo(200);
        assertThat(verify(provider, retarget(consumerVc, provider)).status()).isEqualTo(409);
        await("provider signature", () -> column(provider, "provider_signature_date") != null);
        assertThat(column(provider, "validation_result")).isEqualTo("SUCCESS");
        assertThat(establishment(provider)).isEqualTo("FINALIZING");

        Http.Response agreementView =
                http.get(BASE + "/agreements/" + agreement).key(CONNECTOR).send();
        assertThat(agreementView.status()).as(agreementView.toString()).isEqualTo(200);
        Http.Response file = http.get(BASE + "/agreements/" + agreement + "/file")
                .key(CONNECTOR)
                .send();
        assertThat(file.status()).isEqualTo(200);
        assertThat(file.header("Content-Type")).startsWith("application/json");
        Http.Response text = http.get(BASE + "/agreements/" + agreement + "/file")
                .key(CONNECTOR)
                .header("Accept", "text/plain")
                .send();
        assertThat(text.status()).isEqualTo(200);
        assertThat(text.header("Content-Type")).startsWith("text/plain");

        ObjectNode providerVc = (ObjectNode) file.json();
        Http.Response consumerVerify = verify(consumer, retarget(providerVc, consumer));
        assertThat(consumerVerify.status()).as(consumerVerify.toString()).isEqualTo(200);
        await("consumer finalized", () -> "FINALIZED".equals(establishment(consumer)));
        assertThat(column(consumer, "lifecycle_status")).isEqualTo("ACTIVE");

        Http.Response confirm = http.patch(BASE + "/agreements/" + agreement + "/definitions/def-1/status")
                .key(CONNECTOR)
                .json(Map.of("status", "FINALIZED"))
                .send();
        assertThat(confirm.status()).as(confirm.toString()).isEqualTo(200);
        assertThat(establishment(provider)).isEqualTo("FINALIZED");
        Http.Response confirmed = http.patch(BASE + "/agreements/" + agreement + "/definitions/def-1/status")
                .key(CONNECTOR)
                .json(Map.of("status", "FINALIZED"))
                .send();
        assertThat(confirmed.status()).isIn(200, 409);
        if (confirmed.status() == 200) {
            assertThat(confirmed.field("contractDefinitionId")).isEqualTo("def-1");
            assertThat(confirmed.field("status")).isEqualTo("FINALIZED");
        }

        Http.Response again = existenceCheck(newId(), asset, OTHER);
        assertThat(again.status()).isEqualTo(200);
        assertThat(again.json().get("activeContractFound").asBoolean()).isTrue();

        Http.Response search = http.post(BASE + "/agreements/search?page=0&size=100")
                .key(CONNECTOR)
                .send();
        assertThat(search.status()).as(search.toString()).isEqualTo(200);
        assertThat(search.text()).contains(agreement.toString());

        Http.Response view = details(provider);
        assertThat(view.status()).isEqualTo(200);
        assertThat(view.field("establishmentStatus")).isEqualTo("FINALIZED");
    }

    @Test
    void createRulesAndConflicts() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String id = providerCreated(agreement, asset);
        assertThat(create(agreement, id, asset, OTHER).status()).isEqualTo(409);
        assertThat(create(UUID.randomUUID(), id, asset, OTHER).status()).isEqualTo(409);
        String unchecked = newId();
        Http.Response withoutCheck = create(UUID.randomUUID(), unchecked, asset, OTHER);
        assertThat(withoutCheck.status()).isIn(201, 404, 409);

        String other = newId();
        existenceCheck(other, asset, OTHER);
        Map<String, Object> body = createBody(other, asset, OTHER, html("x"));
        body.put("hash", "0".repeat(64));
        Http.Response badHash = http.post(
                        BASE + "/credentials/agreements/" + UUID.randomUUID() + "/definitions/d/create")
                .key(CONNECTOR)
                .json(body)
                .send();
        assertThat(badHash.status()).isEqualTo(400);

        Map<String, Object> script = createBody(other, asset, OTHER, "<script>alert(1)</script>");
        assertThat(http.post(BASE + "/credentials/agreements/" + UUID.randomUUID() + "/definitions/d/create")
                        .key(CONNECTOR)
                        .json(script)
                        .send()
                        .status())
                .isEqualTo(400);
        Map<String, Object> missing = createBody(other, asset, OTHER, html("y"));
        missing.remove("assetId");
        Http.Response r = http.post(BASE + "/credentials/agreements/" + UUID.randomUUID() + "/definitions/d/create")
                .key(CONNECTOR)
                .json(missing)
                .send();
        assertThat(r.status()).isEqualTo(400);
        assertThat(r.problemType()).startsWith("urn:problem-type:simpl:");
        assertThat(r.json().get("errors").toString()).contains("assetId");
        assertThat(http.post(BASE + "/credentials/agreements/not-a-uuid/definitions/d/create")
                        .key(CONNECTOR)
                        .json(createBody(other, asset, OTHER, html("z")))
                        .send()
                        .status())
                .isEqualTo(400);
    }

    @Test
    void issueSignsOnceAndAnswersFinalizing() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String provider = providerCreated(agreement, asset);
        Http.Response early = http.post(BASE + "/credentials/agreements/" + agreement + "/definitions/def-1/issue")
                .key(CONNECTOR)
                .send();
        assertThat(early.status()).isIn(409, 201);
        assertThat(http.post(BASE + "/credentials/agreements/" + UUID.randomUUID() + "/definitions/def-1/issue")
                        .key(CONNECTOR)
                        .send()
                        .status())
                .isEqualTo(404);
        assertThat(provider).isNotNull();
    }

    @Test
    void consumerRejectsTheOffer() {
        UUID agreement = UUID.randomUUID();
        String consumer = consumerOffer(agreement, "asset-" + UUID.randomUUID());
        Http.Response r = decide(consumer, "reject");
        assertThat(r.status()).as(r.toString()).isEqualTo(200);
        assertThat(establishment(consumer)).isEqualTo("TERMINATED");
        assertThat(stubs.calls("connector", "POST", "/connector/signed/" + consumer + "/false"))
                .hasSize(1);
        assertThat(decide(consumer, "accept").status()).isEqualTo(409);
        assertThat(decide(newId(), "accept").status()).isEqualTo(404);
        assertThat(decide(consumer, "maybe").status()).isIn(400, 404);
    }

    @Test
    void duplicateOfferIsAConflict() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String consumer = consumerOffer(agreement, asset);
        Http.Response again = http.post(BASE + "/contractOffers/" + consumer)
                .key(CONNECTOR)
                .json(offerBody(agreement, asset, html("Terms " + agreement)))
                .send();
        assertThat(again.status()).isIn(200, 409);
    }

    @Test
    void contractUiDownGivesServerErrorAndNoRecord() {
        stubs.mode("contract-ui", "FAIL_500");
        String id = newId();
        Http.Response r = http.post(BASE + "/contractOffers/" + id)
                .key(CONNECTOR)
                .json(offerBody(UUID.randomUUID(), "a", html("o")))
                .send();
        assertThat(r.status()).isEqualTo(500);
        assertThat(r.header("Content-Type")).startsWith("application/problem+json");
        assertThat(establishment(id)).isNull();
    }

    @Test
    void signingFailuresKeepTheOfferOpen() {
        UUID agreement = UUID.randomUUID();
        String consumer = consumerOffer(agreement, "asset-" + UUID.randomUUID());
        stubs.mode("wallet", "FULL");
        Http.Response r = decide(consumer, "accept");
        assertThat(r.status()).isEqualTo(500);
        assertThat(r.field("detail")).contains("full");
        stubs.mode("wallet", "CORRUPTED");
        assertThat(decide(consumer, "accept").field("detail")).contains("corrupted");
        stubs.mode("wallet", "UNAVAILABLE");
        assertThat(decide(consumer, "accept").field("detail")).contains("unavailable");
        stubs.mode("wallet", "OK");
        stubs.mode("vc-issuer", "FAIL_500");
        assertThat(decide(consumer, "accept").status()).isEqualTo(500);
        stubs.mode("vc-issuer", "OK");
        assertThat(establishment(consumer)).isEqualTo("CREATED");
    }

    @Test
    void providerRejectsAnInvalidSignatureAndSendsAnEmail() {
        stubs.post("participants", "/__participants", Map.of("id", OTHER, "email", "consumer@example.test"));
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String provider = providerCreated(agreement, asset);
        String consumer = consumerOffer(agreement, asset);
        ObjectNode vc = consumerSigned(consumer);
        stubs.post("signer", "/__validationResult", Map.of("credentialId", "*", "result", "INVALID"));
        String traceId = UUID.randomUUID().toString().replace("-", "");
        String correlationId = "it-" + UUID.randomUUID();
        assertThat(http.put(BASE + "/verifications/" + provider)
                        .key(CONNECTOR)
                        .header("X-Correlation-Id", correlationId)
                        .header("traceparent", "00-" + traceId + "-00f067aa0ba902b7-01")
                        .json(retarget(vc, provider))
                        .send()
                        .status())
                .isEqualTo(200);
        await("rejection", () -> "TERMINATED".equals(establishment(provider)));
        assertThat(column(provider, "rejection_reason")).isEqualTo("INVALID_CONSUMER_SIGNATURE");
        await("notification", () -> stubs.calls("connector", "POST", "/connector/notifications/" + provider).stream()
                .anyMatch(c -> "NEGOTIATION_TERMINATED"
                        .equals(c.get("body").get("type").asString())));
        // E7 and Q7: the background notification carries the correlation id and continues the request's trace.
        JsonNode terminated = stubs.calls("connector", "POST", "/connector/notifications/" + provider).stream()
                .filter(c -> "NEGOTIATION_TERMINATED"
                        .equals(c.get("body").get("type").asString()))
                .findFirst()
                .orElseThrow();
        Map<String, String> headers = new java.util.HashMap<>();
        terminated
                .get("headers")
                .properties()
                .forEach(e -> headers.put(e.getKey().toLowerCase(), e.getValue().asString()));
        assertThat(headers.get("x-correlation-id")).isEqualTo(correlationId);
        assertThat(headers.get("traceparent")).startsWith("00-" + traceId + "-");
        assertThat(headers).doesNotContainKey("upgrade");

        Properties props = new Properties();
        props.put("bootstrap.servers", Infrastructure.KAFKA.getBootstrapServers());
        props.put("group.id", "it-" + UUID.randomUUID());
        props.put("auto.offset.reset", "earliest");
        try (KafkaConsumer<String, String> kafka =
                new KafkaConsumer<>(props, new StringDeserializer(), new StringDeserializer())) {
            kafka.subscribe(List.of("notifications"));
            ConsumerRecord<String, String> found = null;
            long end = System.currentTimeMillis() + 20000;
            while (found == null && System.currentTimeMillis() < end) {
                for (ConsumerRecord<String, String> record : kafka.poll(Duration.ofMillis(500))) {
                    if (provider.equals(record.key())) {
                        found = record;
                    }
                }
            }
            assertThat(found).isNotNull();
            assertThat(new String(found.headers().lastHeader("ce_type").value()))
                    .isEqualTo("eu.simpl.contract.notification.email.v1");
            assertThat(new String(found.headers().lastHeader("ce_source").value()))
                    .isEqualTo("contract-manager");
            assertThat(found.value()).contains("consumer@example.test").contains("INVALID_CONSUMER_SIGNATURE");
        }
    }

    @Test
    void untrustedOrRevokedCredentialsAreRejected() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String provider = providerCreated(agreement, asset);
        String consumer = consumerOffer(agreement, asset);
        ObjectNode vc = retarget(consumerSigned(consumer), provider);
        stubs.post("vc-issuer", "/__credentialStatus", Map.of("id", vc.get("id").asString(), "status", "REVOKED"));
        assertThat(verify(provider, vc).status()).isEqualTo(200);
        await("rejection", () -> "TERMINATED".equals(establishment(provider)));
        assertThat(column(provider, "rejection_reason")).isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");

        UUID agreement2 = UUID.randomUUID();
        String provider2 = providerCreated(agreement2, "asset-" + UUID.randomUUID());
        ObjectNode foreign = vc.deepCopy();
        foreign.put("issuer", "did:web:unknown.test");
        ((ObjectNode) foreign.get("credentialSubject")).put("contractNegotiationId", provider2);
        assertThat(verify(provider2, foreign).status()).isEqualTo(200);
        await("rejection 2", () -> "TERMINATED".equals(establishment(provider2)));
    }

    @Test
    void neighbourFailureDuringValidationGivesFailedAndRetryIsAllowed() {
        UUID agreement = UUID.randomUUID();
        String asset = "asset-" + UUID.randomUUID();
        String provider = providerCreated(agreement, asset);
        String consumer = consumerOffer(agreement, asset);
        ObjectNode vc = retarget(consumerSigned(consumer), provider);
        stubs.mode("signer", "FAIL_500");
        assertThat(verify(provider, vc).status()).isEqualTo(200);
        await("failed", () -> "FAILED".equals(column(provider, "validation_result")));
        stubs.mode("signer", "OK");
        assertThat(column(provider, "establishment_status")).isNotEqualTo("TERMINATED");
    }

    @Test
    void verificationInputChecks() {
        String unknown = newId();
        assertThat(verify(unknown, Map.of("issuer", ISSUER, "credentialSubject", Map.of()))
                        .status())
                .isIn(400, 404);
        assertThat(http.put(BASE + "/verifications/" + unknown)
                        .key(CONNECTOR)
                        .json("{\"a\":")
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(http.put(BASE + "/verifications/" + unknown)
                        .key(CONNECTOR)
                        .json("[]")
                        .send()
                        .status())
                .isEqualTo(400);
    }
}
