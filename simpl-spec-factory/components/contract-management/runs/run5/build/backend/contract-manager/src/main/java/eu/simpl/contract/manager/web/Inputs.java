package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.JsonInput;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.manager.domain.LifecycleAction;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.service.Requests;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import tools.jackson.databind.ObjectMapper;

/** Reads and validates the request bodies and path parameters of the Contract Manager (D11, D12, D22, D36). */
final class Inputs {

    private Inputs() {}

    static String path(String name, String value, Pattern pattern) {
        if (value == null
                || value.length() > TextRules.ID_MAX
                || !pattern.matcher(value).matches()) {
            throw ApiException.badRequest(name, "does not match " + pattern.pattern());
        }
        return value;
    }

    static Requests.Search search(ObjectMapper mapper, byte[] body) {
        JsonInput in = JsonInput.parse(mapper, body, true)
                .allowOnly(
                        Set.of("consumerId", "assetId", "contractAgreementId", "contractDefinitionId", "providerId"));
        Requests.Search search = new Requests.Search(
                in.string("consumerId", true, TextRules.PARTICIPANT_ID, TextRules.ID_MAX),
                in.string("assetId", true, TextRules.ID, TextRules.ID_MAX),
                in.string("contractAgreementId", false, TextRules.ID, TextRules.ID_MAX),
                in.string("contractDefinitionId", false, TextRules.ID, TextRules.ID_MAX),
                in.string("providerId", false, TextRules.PARTICIPANT_ID, TextRules.ID_MAX));
        in.done();
        return search;
    }

    static JsonInput billingFilters(ObjectMapper mapper, byte[] body) {
        return JsonInput.parse(mapper, body, false)
                .allowOnly(Set.of("contractDefinitionId", "assetId", "providerId", "consumerId"));
    }

    static Requests.Create create(ObjectMapper mapper, byte[] body, boolean required) {
        JsonInput in = JsonInput.parse(mapper, body, required)
                .allowOnly(Set.of(
                        "contractNegotiationId",
                        "assetId",
                        "providerId",
                        "consumerId",
                        "contractOfferId",
                        "resourceName",
                        "providerName",
                        "consumerName",
                        "humanReadable",
                        "hash"));
        Requests.Create create = new Requests.Create(
                in.string("contractNegotiationId", true, TextRules.ID, TextRules.ID_MAX),
                in.string("assetId", true, TextRules.ID, TextRules.ID_MAX),
                in.string("providerId", true, TextRules.PARTICIPANT_ID, TextRules.ID_MAX),
                in.string("consumerId", true, TextRules.PARTICIPANT_ID, TextRules.ID_MAX),
                in.string("contractOfferId", false, TextRules.ID, TextRules.ID_MAX),
                in.text("resourceName", false, TextRules.NAME_MAX),
                in.text("providerName", false, TextRules.NAME_MAX),
                in.text("consumerName", false, TextRules.NAME_MAX),
                in.string("humanReadable", true, null, TextRules.HUMAN_READABLE_MAX),
                in.string("hash", true, TextRules.HASH, 64));
        TextRules.checkOffer(in, create.humanReadable(), create.hash());
        in.done();
        return create;
    }

    static Requests.Offer offer(ObjectMapper mapper, byte[] body) {
        JsonInput in = JsonInput.parse(mapper, body, true)
                .allowOnly(Set.of(
                        "humanReadable",
                        "hash",
                        "status",
                        "assetId",
                        "providerId",
                        "consumerId",
                        "contractAgreementId",
                        "resourceName",
                        "providerName",
                        "consumerName"));
        Requests.Offer offer = new Requests.Offer(
                in.string("humanReadable", true, null, TextRules.HUMAN_READABLE_MAX),
                in.string("hash", true, TextRules.HASH, 64),
                in.string("assetId", false, TextRules.ID, TextRules.ID_MAX),
                in.string("providerId", false, TextRules.PARTICIPANT_ID, TextRules.ID_MAX),
                in.string("consumerId", false, TextRules.PARTICIPANT_ID, TextRules.ID_MAX),
                in.string("contractAgreementId", false, TextRules.ID, TextRules.ID_MAX),
                in.text("resourceName", false, TextRules.NAME_MAX),
                in.text("providerName", false, TextRules.NAME_MAX),
                in.text("consumerName", false, TextRules.NAME_MAX));
        String status = in.string("status", false, null, 16);
        if (status != null && !"CREATED".equals(status)) {
            in.addViolation("status", "must be CREATED when given");
        }
        TextRules.checkOffer(in, offer.humanReadable(), offer.hash());
        in.done();
        return offer;
    }

    /** {action, reason}: reason required for five actions, 1 to 1000 characters (D22). */
    static Object[] action(ObjectMapper mapper, byte[] body) {
        JsonInput in = JsonInput.parse(mapper, body, true).allowOnly(Set.of("action", "reason"));
        LifecycleAction action = in.enumValue("action", true, LifecycleAction.class);
        String reason =
                in.text("reason", action != null && LifecycleRules.reasonRequired(action), TextRules.REASON_MAX);
        in.done();
        return new Object[] {action, reason};
    }

    static Requests.LifecycleMessage message(ObjectMapper mapper, byte[] body) {
        JsonInput in = JsonInput.parse(mapper, body, true)
                .allowOnly(Set.of("messageId", "action", "reason", "occurredAt", "senderId"));
        String messageId = in.string("messageId", true, TextRules.UUID, 36);
        LifecycleAction action = in.enumValue("action", true, LifecycleAction.class);
        String reason =
                in.text("reason", action != null && LifecycleRules.reasonRequired(action), TextRules.REASON_MAX);
        in.dateTime("occurredAt", false);
        String senderId = in.string("senderId", true, TextRules.PARTICIPANT_ID, TextRules.ID_MAX);
        in.done();
        return new Requests.LifecycleMessage(UUID.fromString(messageId), action, reason, senderId);
    }
}
