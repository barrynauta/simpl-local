package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/** Lifecycle actions, inbound messages, listing, details and consent (D7, D21, D22, D23, D43, D44, D65). */
class LifecycleIT extends AbstractIT {

    @Autowired
    UsageContractRepository contracts;

    private String active(Side side, String resource) {
        UsageContract c = new UsageContract();
        c.contractNegotiationId = newId();
        c.side = side;
        c.contractAgreementId = UUID.randomUUID();
        c.contractDefinitionId = "def-1";
        c.assetId = "asset-" + UUID.randomUUID();
        c.providerId = side == Side.PROVIDER ? SELF : OTHER;
        c.consumerId = side == Side.PROVIDER ? OTHER : SELF;
        c.resourceName = resource;
        c.providerName = "Provider " + resource;
        c.humanReadable = html("t");
        c.offerHash = "a".repeat(64);
        c.establishmentStatus = EstablishmentStatus.CREATED;
        c.createdDate = Instant.now();
        c.lastUpdatedDate = Instant.now();
        contracts.insert(c);
        c = contracts.find(c.contractNegotiationId).orElseThrow();
        c.finalizeEstablishment();
        assertThat(contracts.update(c)).isTrue();
        return c.contractNegotiationId;
    }

    private Http.Response act(String id, String action, String reason, String token) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("action", action);
        if (reason != null) {
            body.put("reason", reason);
        }
        return http.post(BASE + "/usageContracts/" + id + "/actions")
                .bearer(token)
                .json(body)
                .send();
    }

    private Http.Response message(String id, String action, String reason, String sender, UUID messageId) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("messageId", messageId.toString());
        body.put("action", action);
        if (reason != null) {
            body.put("reason", reason);
        }
        body.put("senderId", sender);
        body.put("occurredAt", "2026-06-01T10:00:00Z");
        return http.post(BASE + "/usageContracts/" + id + "/lifecycleMessages")
                .key(CONNECTOR)
                .json(body)
                .send();
    }

    @Test
    void revocationRequestedByTheConsumerAndAcceptedByTheProvider() {
        String consumer = active(Side.CONSUMER, "Weather");
        Http.Response view = details(consumer);
        assertThat(view.json().get("availableActions").toString()).contains("REQUEST_REVOCATION");
        assertThat(act(consumer, "REQUEST_REVOCATION", null, TestTokens.writer())
                        .status())
                .isEqualTo(400);
        Http.Response requested = act(consumer, "REQUEST_REVOCATION", "No longer needed", TestTokens.writer());
        assertThat(requested.status()).as(requested.toString()).isEqualTo(200);
        assertThat(requested.field("processStatus")).isEqualTo("REVOCATION_REQUESTED");
        JsonNode sent = stubs.calls("counterparty").getLast();
        assertThat(sent.get("path").asString()).endsWith("/usageContracts/" + consumer + "/lifecycleMessages");
        assertThat(sent.get("headers").get("X-Api-Key").asString()).isEqualTo("k-counterparty");
        assertThat(sent.get("body").get("senderId").asString()).isEqualTo(SELF);
        assertThat(act(consumer, "REQUEST_REVOCATION", "again", TestTokens.writer())
                        .status())
                .isEqualTo(409);
        assertThat(act(consumer, "SUSPEND", "not mine", TestTokens.writer()).status())
                .isEqualTo(409);

        Http.Response accepted = message(consumer, "ACCEPT_REVOCATION", null, OTHER, UUID.randomUUID());
        assertThat(accepted.status()).as(accepted.toString()).isEqualTo(200);
        assertThat(column(consumer, "lifecycle_status")).isEqualTo("REVOKED");
        assertThat(details(consumer).json().get("lastRequest").toString()).contains("ACCEPT_REVOCATION");
    }

    @Test
    void providerSuspendsAndReactivatesAfterARequest() {
        String provider = active(Side.PROVIDER, "Traffic");
        assertThat(act(provider, "SUSPEND", "maintenance", TestTokens.writer()).field("lifecycleStatus"))
                .isEqualTo("SUSPENDED");
        UUID messageId = UUID.randomUUID();
        Http.Response request = message(provider, "REQUEST_REACTIVATION", "please", OTHER, messageId);
        assertThat(request.status()).as(request.toString()).isEqualTo(200);
        assertThat(column(provider, "process_status")).isEqualTo("REACTIVATION_PENDING");
        assertThat(message(provider, "REQUEST_REACTIVATION", "please", OTHER, messageId)
                        .status())
                .isEqualTo(200);
        assertThat(message(provider, "REQUEST_REACTIVATION", "please", "did:web:intruder", UUID.randomUUID())
                        .status())
                .isEqualTo(403);
        assertThat(act(provider, "REACTIVATE", null, TestTokens.writer()).field("lifecycleStatus"))
                .isEqualTo("ACTIVE");
        assertThat(act(provider, "TERMINATE", "end", TestTokens.writer()).field("lifecycleStatus"))
                .isEqualTo("TERMINATED");
        assertThat(act(provider, "TERMINATE", "end", TestTokens.writer()).status())
                .isEqualTo(409);
    }

    @Test
    void counterpartyFailureLeavesTheContractUnchanged() {
        String provider = active(Side.PROVIDER, "Energy");
        stubs.mode("counterparty", "FAIL_500");
        Http.Response r = act(provider, "SUSPEND", "x", TestTokens.writer());
        assertThat(r.status()).isEqualTo(500);
        assertThat(r.field("detail")).contains("unavailable");
        assertThat(column(provider, "lifecycle_status")).isEqualTo(LifecycleStatus.ACTIVE.name());
        stubs.mode("counterparty", "OK");
    }

    @Test
    void messageValidation() {
        String provider = active(Side.PROVIDER, "Health");
        assertThat(message(provider, "FLY", null, OTHER, UUID.randomUUID()).status())
                .isEqualTo(400);
        assertThat(message(newId(), "SUSPEND", "r", OTHER, UUID.randomUUID()).status())
                .isEqualTo(404);
        assertThat(message(provider, "SUSPEND", "r", OTHER, UUID.randomUUID()).status())
                .isEqualTo(403);
        assertThat(message(provider, "ACCEPT_REVOCATION", null, OTHER, UUID.randomUUID())
                        .status())
                .isEqualTo(409);
        assertThat(act(provider, "FLY", null, TestTokens.writer()).status()).isEqualTo(400);
        assertThat(act(newId(), "SUSPEND", "r", TestTokens.writer()).status()).isEqualTo(404);
        Map<String, Object> bad =
                Map.of("messageId", "nope", "action", "SUSPEND", "senderId", OTHER, "occurredAt", "never");
        assertThat(http.post(BASE + "/usageContracts/" + provider + "/lifecycleMessages")
                        .key(CONNECTOR)
                        .json(bad)
                        .send()
                        .status())
                .isEqualTo(400);
        assertThat(act(provider, "SUSPEND", "x".repeat(1001), TestTokens.writer())
                        .status())
                .isEqualTo(400);
        assertThat(act(provider, "SUSPEND", "bad\u0007bell", TestTokens.writer())
                        .status())
                .isEqualTo(400);
        // D30: a reason is plain text, stored as given and returned JSON-encoded; markup is not refused.
        assertThat(act(provider, "SUSPEND", "<b>bold</b>\nline", TestTokens.writer())
                        .status())
                .isEqualTo(200);
        Http.Response details = http.get(BASE + "/usageContracts/" + provider)
                .bearer(TestTokens.reader())
                .send();
        assertThat(details.json().get("lastRequest").get("reason").asText()).isEqualTo("<b>bold</b>\nline");
    }

    @Test
    void listingFiltersAndPages() {
        String marker = "List" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 3; i++) {
            active(Side.CONSUMER, marker + i);
        }
        Http.Response page = http.get(BASE + "/usageContracts?resourceName=" + marker.toLowerCase() + "&size=2")
                .bearer(TestTokens.reader())
                .send();
        assertThat(page.status()).isEqualTo(200);
        assertThat(page.json().get("totalItems").asInt()).isEqualTo(3);
        assertThat(page.json().get("items").size()).isEqualTo(2);
        assertThat(page.json().get("size").asInt()).isEqualTo(2);
        Http.Response second = http.get(BASE + "/usageContracts?resourceName=" + marker + "&size=2&page=1")
                .bearer(TestTokens.reader())
                .send();
        assertThat(second.json().get("items").size()).isEqualTo(1);
        Http.Response byProvider = http.get(BASE + "/usageContracts?providerName=Provider%20" + marker + "1"
                        + "&lifecycleStatus=ACTIVE&processStatus=NONE")
                .bearer(TestTokens.reader())
                .send();
        assertThat(byProvider.json().get("totalItems").asInt()).isEqualTo(1);
        assertThat(http.get(BASE + "/usageContracts?resourceName=%25_" + marker)
                        .bearer(TestTokens.reader())
                        .send()
                        .json()
                        .get("totalItems")
                        .asInt())
                .isZero();
    }

    @Test
    void consentAssertionIsReadLive() {
        String consumer = active(Side.PROVIDER, "Consent");
        assertThat(details(active(Side.CONSUMER, "NoConsent")).json().get("consentAssertion"))
                .isNull();
        stubs.post(
                "consent",
                "/__consentAssertions",
                Map.of("consentAssertionId", "ca-1", "contractNegotiationId", consumer));
        Http.Response view = details(consumer);
        assertThat(view.status()).isEqualTo(200);
        assertThat(view.json().get("consentAssertion").toString())
                .contains("ca-1")
                .contains("/consentAssertions/ca-1");
        assertThat(view.json().get("availableActions").toString()).contains("UPDATE_CONSENT");
        stubs.mode("consent", "FAIL_500");
        Http.Response degraded = details(consumer);
        assertThat(degraded.status()).isIn(200, 500);
        stubs.mode("consent", "OK");
    }

    @Test
    void statistics() {
        active(Side.PROVIDER, "Stats");
        Http.Response r =
                http.get(BASE + "/reporting/contractStatistics").key(MONITORING).send();
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.json().get("usageContractsByStatus").size()).isEqualTo(5);
        assertThat(r.text()).contains("FINALIZED");
    }
}
