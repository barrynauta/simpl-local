package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.common.testing.StubServer;
import eu.simpl.contract.manager.domain.Enums.LifecycleAction;
import eu.simpl.contract.manager.service.LifecycleService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Validation effects (D16, D17, D20, D41, D47) and lifecycle actions (D7, D22, D43, D44). */
class ValidationLifecycleTest extends IntegrationBase {

    private JsonNode validated(String id) {
        return await(
                id,
                d -> d.has("validation")
                        && d.get("validation").has("result")
                        && !"PENDING".equals(d.get("validation").get("result").asString())
                        && !"IN_PROGRESS"
                                .equals(d.get("validation").get("result").asString()));
    }

    @Test
    void integrityMismatchRejectsTerminatesAndSendsTheEmail() throws Exception {
        String[] p = providerCreated();
        try (KafkaConsumer<String, String> consumer = consumer()) {
            Resp r = connector(
                    "PUT",
                    "/verifications/" + p[0],
                    vc(p[0], p[3], SELF, OTHER, "0".repeat(64), null).toString());
            assertThat(r.status()).isEqualTo(200);
            JsonNode d = await(
                    p[0], x -> "TERMINATED".equals(x.get("establishmentStatus").asString()));
            assertThat(d.get("validation").get("result").asString()).isEqualTo("REJECTED");
            assertThat(d.get("validation").get("rejectionReason").asString()).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
            assertThat(d.get("lifecycleStatus").asString()).isEqualTo("TERMINATED");
            assertThat(awaitCalls("/connector/notifications/" + p[0], 2).stream()
                            .map(StubServer.Call::body)
                            .toList()
                            .toString())
                    .contains("NEGOTIATION_TERMINATED", "PAYLOAD_INTEGRITY_MISMATCH");
            ConsumerRecord<String, String> email = poll(consumer, p[0]);
            assertThat(email.value()).contains("consumer@example.test", "PAYLOAD_INTEGRITY_MISMATCH");
            Map<String, String> h = new java.util.HashMap<>();
            for (Header header : email.headers()) {
                h.put(header.key(), new String(header.value()));
            }
            assertThat(h)
                    .containsEntry("ce_specversion", "1.0")
                    .containsEntry("ce_source", "contract-manager")
                    .containsKey("ce_id");
            assertThat(h.get("ce_type")).isEqualTo("eu.simpl.contract.notification.email.v1");
        }
    }

    @Test
    void rejectionReasonsFollowTheCheckOrder() {
        String[] a = providerCreated();
        var noHash = vc(a[0], a[3], SELF, OTHER, HASH, null);
        ((tools.jackson.databind.node.ObjectNode) noHash.get("credentialSubject")).remove("offerHash");
        connector("PUT", "/verifications/" + a[0], noHash.toString());
        assertThat(validated(a[0]).get("validation").get("rejectionReason").asString())
                .isEqualTo("SCHEMA_OR_CONTENT_VALIDATION_FAILURE");

        String[] b = providerCreated();
        var expired = vc(b[0], b[3], SELF, OTHER, HASH, null).put("validUntil", "2020-01-01T00:00:00Z");
        connector("PUT", "/verifications/" + b[0], expired.toString());
        assertThat(validated(b[0]).get("validation").get("rejectionReason").asString())
                .isEqualTo("CONTRACT_VALIDITY_ISSUE");

        String[] c = providerCreated();
        connector(
                "PUT",
                "/verifications/" + c[0],
                vc(c[0], c[3], SELF, OTHER, HASH, null)
                        .put("issuer", "did:web:evil.test")
                        .toString());
        assertThat(validated(c[0]).get("validation").get("rejectionReason").asString())
                .isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");

        STUB.on("POST", "/signer/signatures/validation", 200, "{\"result\":\"INVALID\"}");
        String[] d = providerCreated();
        connector(
                "PUT",
                "/verifications/" + d[0],
                vc(d[0], d[3], SELF, OTHER, HASH, null).toString());
        assertThat(validated(d[0]).get("validation").get("rejectionReason").asString())
                .isEqualTo("INVALID_CONSUMER_SIGNATURE");

        STUB.on("GET", "/vc-issuer/credentials/status", 200, "{\"status\":\"REVOKED\"}");
        String[] e = providerCreated();
        connector(
                "PUT",
                "/verifications/" + e[0],
                vc(e[0], e[3], SELF, OTHER, HASH, null).toString());
        assertThat(validated(e[0]).get("validation").get("rejectionReason").asString())
                .isEqualTo("CONSUMER_CREDENTIAL_TRUST_ISSUE");
    }

    @Test
    void technicalFailureKeepsTheRecordOpenForAResubmission() {
        STUB.on("POST", "/signer/signatures/validation", 500, "{}");
        String[] p = providerCreated();
        connector(
                "PUT",
                "/verifications/" + p[0],
                vc(p[0], p[3], SELF, OTHER, HASH, null).toString());
        JsonNode d = validated(p[0]);
        assertThat(d.get("validation").get("result").asString()).isEqualTo("FAILED");
        assertThat(d.get("validation").get("rejectionReason").asString()).isEqualTo("TECHNICAL_VALIDATION_ERROR");
        assertThat(d.get("establishmentStatus").asString()).isEqualTo("FINALIZING");
        assertThat(d.has("providerSignatureDate")).isFalse();
        assertThat(awaitCalls("/connector/notifications/" + p[0], 2).stream()
                        .map(StubServer.Call::body)
                        .toList()
                        .toString())
                .contains("VALIDATION_FAILED");
        STUB.on("POST", "/signer/signatures/validation", 200, "{\"result\":\"VALID\"}");
        sleep(2100);
        assertThat(connector(
                                "PUT",
                                "/verifications/" + p[0],
                                vc(p[0], p[3], SELF, OTHER, HASH, null).toString())
                        .status())
                .isEqualTo(200);
        await(p[0], x -> x.has("providerSignatureDate"));
    }

    @Test
    void existingUsageContractIsRejectedOnTheProviderSide() {
        String[] first = providerActive();
        String pn = id();
        String body = createBody(pn, first[3]);
        assertThat(connector("POST", "/credentials/agreements/" + id() + "/definitions/d/create", body)
                        .status())
                .isEqualTo(201);
        connector(
                "PUT",
                "/verifications/" + pn,
                vc(pn, first[3], SELF, OTHER, HASH, null).toString());
        assertThat(validated(pn).get("validation").get("rejectionReason").asString())
                .isEqualTo("EXISTING_USAGE_CONTRACT");
    }

    @Test
    void consumerSideRejectionDoesNotEmail() {
        String[] c = consumerAccepted();
        Resp put = connector(
                "PUT",
                "/verifications/" + c[0],
                vc(c[0], c[2], OTHER, SELF, HASH, id()).toString());
        String corr = put.raw().headers().firstValue("X-Correlation-Id").orElseThrow();
        JsonNode d = await(
                c[0], x -> "TERMINATED".equals(x.get("establishmentStatus").asString()));
        assertThat(d.get("validation").get("rejectionReason").asString()).isEqualTo("PAYLOAD_INTEGRITY_MISMATCH");
        sleep(500);
        assertThat(STUB.calls("/participants/.*").stream().filter(x -> corr.equals(x.header("X-Correlation-Id"))))
                .isEmpty();
    }

    @Test
    void lifecycleActionsOnBothSidesAndTheirMessages() {
        String[] p = providerActive();
        Resp bad = writer("POST", "/usageContracts/" + p[0] + "/actions", "{\"action\":\"SUSPEND\"}");
        assertThat(bad.status()).isEqualTo(400);
        assertThat(bad.body()).contains("reason");
        Resp s = writer(
                "POST", "/usageContracts/" + p[0] + "/actions", "{\"action\":\"SUSPEND\",\"reason\":\"Late payment\"}");
        assertThat(s.status()).as(s.body()).isEqualTo(200);
        assertThat(s.text("lifecycleStatus")).isEqualTo("SUSPENDED");
        StubServer.Call msg = STUB.calls("/counterparty/usageContracts/" + p[0] + "/lifecycleMessages")
                .get(0);
        assertThat(msg.header("X-Api-Key")).isEqualTo("it-counterparty");
        assertThat(msg.body()).contains("\"action\":\"SUSPEND\"", "Late payment", SELF);
        assertThat(writer(
                                "POST",
                                "/usageContracts/" + p[0] + "/actions",
                                "{\"action\":\"SUSPEND\",\"reason\":\"again\"}")
                        .status())
                .isEqualTo(409);
        assertThat(writer(
                                "POST",
                                "/usageContracts/" + p[0] + "/actions",
                                "{\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"x\"}")
                        .status())
                .isEqualTo(409);
        assertThat(user("POST", "/usageContracts/" + p[0] + "/actions", "{\"action\":\"REACTIVATE\"}", "CONTRACT_READ")
                        .status())
                .isEqualTo(403);
        assertThat(writer("POST", "/usageContracts/" + p[0] + "/actions", "{\"action\":\"REACTIVATE\"}")
                        .text("lifecycleStatus"))
                .isEqualTo("ACTIVE");

        STUB.on("POST", "/counterparty/usageContracts/.+/lifecycleMessages", 503, "{}");
        assertThat(writer(
                                "POST",
                                "/usageContracts/" + p[0] + "/actions",
                                "{\"action\":\"TERMINATE\",\"reason\":\"end\"}")
                        .status())
                .isEqualTo(500);
        assertThat(details(p[0]).get("lifecycleStatus").asString()).isEqualTo("ACTIVE");
        STUB.on("POST", "/counterparty/usageContracts/.+/lifecycleMessages", 409, "{}");
        assertThat(writer(
                                "POST",
                                "/usageContracts/" + p[0] + "/actions",
                                "{\"action\":\"TERMINATE\",\"reason\":\"end\"}")
                        .status())
                .isIn(409, 500);

        String[] notAgreed = providerCreated();
        assertThat(writer(
                                "POST",
                                "/usageContracts/" + notAgreed[0] + "/actions",
                                "{\"action\":\"TERMINATE\",\"reason\":\"x\"}")
                        .status())
                .isEqualTo(409);
        assertThat(writer("POST", "/usageContracts/" + id() + "/actions", "{\"action\":\"TERMINATE\",\"reason\":\"x\"}")
                        .status())
                .isEqualTo(404);
        assertThat(writer("POST", "/usageContracts/" + p[0] + "/actions", "{\"action\":\"FLY\"}")
                        .status())
                .isEqualTo(400);
    }

    @Test
    void inboundLifecycleMessages() {
        String[] c = consumerActive();
        String mid = LifecycleService.messageId(c[0], LifecycleAction.SUSPEND, 99);
        String body = "{\"messageId\":\"" + mid
                + "\",\"action\":\"SUSPEND\",\"reason\":\"Late\",\"occurredAt\":\"2026-01-01T00:00:00Z\",\"senderId\":\""
                + OTHER + "\"}";
        Resp r = connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", body);
        assertThat(r.status()).as(r.body()).isEqualTo(200);
        assertThat(r.text("lifecycleStatus")).isEqualTo("SUSPENDED");
        assertThat(connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", body)
                        .status())
                .isEqualTo(200);
        JsonNode d = details(c[0]);
        assertThat(d.get("lifecycleStatus").asString()).isEqualTo("SUSPENDED");
        assertThat(d.toString()).contains("COUNTERPARTY");

        String forged = body.replace(OTHER, "did:web:someone.else.test").replace(mid, id());
        assertThat(connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", forged)
                        .status())
                .isEqualTo(403);
        String wrongActor = "{\"messageId\":\"" + id()
                + "\",\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"x\",\"senderId\":\"" + OTHER + "\"}";
        assertThat(connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", wrongActor)
                        .status())
                .isEqualTo(403);
        String notFitting = "{\"messageId\":\"" + id() + "\",\"action\":\"SUSPEND\",\"reason\":\"x\",\"senderId\":\""
                + OTHER + "\"}";
        assertThat(connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", notFitting)
                        .status())
                .isEqualTo(409);
        assertThat(connector("POST", "/usageContracts/" + id() + "/lifecycleMessages", notFitting)
                        .status())
                .isEqualTo(404);
        assertThat(connector(
                                "POST",
                                "/usageContracts/" + c[0] + "/lifecycleMessages",
                                "{\"messageId\":\"x\",\"action\":\"SUSPEND\",\"senderId\":\"" + OTHER + "\"}")
                        .status())
                .isEqualTo(400);

        Resp ask = writer(
                "POST",
                "/usageContracts/" + c[0] + "/actions",
                "{\"action\":\"REQUEST_REACTIVATION\",\"reason\":\"paid\"}");
        assertThat(ask.text("processStatus")).isEqualTo("REACTIVATION_REQUESTED");
        String react = "{\"messageId\":\"" + id() + "\",\"action\":\"REACTIVATE\",\"senderId\":\"" + OTHER + "\"}";
        assertThat(connector("POST", "/usageContracts/" + c[0] + "/lifecycleMessages", react)
                        .text("lifecycleStatus"))
                .isEqualTo("ACTIVE");
    }

    private static KafkaConsumer<String, String> consumer() {
        Properties p = new Properties();
        p.put("bootstrap.servers", KAFKA_C.getBootstrapServers());
        p.put("group.id", "it-" + id());
        p.put("auto.offset.reset", "earliest");
        p.put("key.deserializer", StringDeserializer.class.getName());
        p.put("value.deserializer", StringDeserializer.class.getName());
        KafkaConsumer<String, String> c = new KafkaConsumer<>(p);
        c.subscribe(List.of("notifications"));
        return c;
    }

    private static ConsumerRecord<String, String> poll(KafkaConsumer<String, String> c, String marker) {
        long end = System.currentTimeMillis() + 30000;
        List<String> seen = new ArrayList<>();
        while (System.currentTimeMillis() < end) {
            for (ConsumerRecord<String, String> r : c.poll(Duration.ofMillis(500))) {
                seen.add(r.value());
                if (r.value().contains(marker) || (r.key() != null && r.key().contains(marker))) {
                    return r;
                }
            }
        }
        throw new AssertionError("no email for " + marker + " in " + seen);
    }
}
