package eu.simpl.contract.manager.web;

import eu.simpl.contract.manager.domain.AvailableActions;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.service.ConsentLookup.ConsentAssertion;
import eu.simpl.contract.manager.store.Page;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Wire representations; fields without a value are left out (D21). Dates are RFC 3339 UTC (D55). */
final class Views {

    private Views() {}

    static Map<String, Object> usageContract(UsageContract c, boolean canWrite, ConsentAssertion consent) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractNegotiationId", c.contractNegotiationId);
        put(v, "side", c.side);
        put(v, "contractAgreementId", c.contractAgreementId);
        put(v, "resourceDescriptionId", c.assetId);
        put(v, "resourceName", c.resourceName);
        put(v, "consumerId", c.consumerId);
        put(v, "consumerName", c.consumerName);
        put(v, "providerId", c.providerId);
        put(v, "providerName", c.providerName);
        put(v, "lifecycleStatus", c.lifecycleStatus);
        put(v, "processStatus", c.processStatus);
        put(v, "establishmentStatus", c.establishmentStatus);
        put(v, "offerStatus", c.offerStatus);
        put(v, "expirationDate", c.expirationDate);
        put(v, "consumerSignatureDate", c.consumerSignatureDate);
        put(v, "providerSignatureDate", c.providerSignatureDate);
        if (c.validationResult != null) {
            Map<String, Object> validation = new LinkedHashMap<>();
            put(validation, "result", c.validationResult);
            put(validation, "rejectionReason", c.rejectionReason);
            put(validation, "detail", c.validationDetail);
            put(validation, "validatedAt", c.validatedAt);
            v.put("validation", validation);
        }
        if (c.lastRequestAction != null) {
            Map<String, Object> request = new LinkedHashMap<>();
            put(request, "action", c.lastRequestAction);
            put(request, "reason", c.lastRequestReason);
            put(request, "requestedBy", c.lastRequestBy);
            put(request, "requestedDate", c.lastRequestDate);
            v.put("lastRequest", request);
        }
        if (consent != null) {
            Map<String, Object> assertion = new LinkedHashMap<>();
            put(assertion, "consentAssertionId", consent.consentAssertionId());
            put(assertion, "status", consent.status());
            put(assertion, "manageUrl", consent.manageUrl());
            v.put("consentAssertion", assertion);
        }
        v.put("availableActions", AvailableActions.of(c, canWrite, consent != null));
        put(v, "createdDate", c.createdDate);
        put(v, "lastUpdatedDate", c.lastUpdatedDate);
        return v;
    }

    /** ContractAgreementData with lifecycleStatus (D22); 'status' is the establishment status (D5). */
    static Map<String, Object> agreement(UsageContract c) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractAgreementId", c.contractAgreementId);
        put(v, "contractDefinitionId", c.contractDefinitionId);
        put(v, "consumerSignatureDate", c.consumerSignatureDate);
        put(v, "providerSignatureDate", c.providerSignatureDate);
        put(v, "status", c.establishmentStatus);
        put(v, "lifecycleStatus", c.lifecycleStatus);
        put(v, "contractNegotiationId", c.contractNegotiationId);
        put(v, "assetId", c.assetId);
        put(v, "providerId", c.providerId);
        put(v, "consumerId", c.consumerId);
        put(v, "contractOfferId", c.contractOfferId);
        return v;
    }

    static Map<String, Object> confirmation(String agreementId, String definitionId, Object status) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractAgreementId", agreementId);
        v.put("contractDefinitionId", definitionId);
        v.put("status", String.valueOf(status));
        return v;
    }

    static Map<String, Object> initiated(String contractNegotiationId) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", contractNegotiationId);
        v.put("status", "INITIATED");
        return v;
    }

    static <T> Map<String, Object> page(Page<T> page, Function<T, Object> item) {
        Map<String, Object> v = new LinkedHashMap<>();
        List<Object> items = page.items().stream().map(item).toList();
        v.put("items", items);
        v.put("page", page.page());
        v.put("size", page.size());
        v.put("totalItems", page.totalItems());
        return v;
    }

    private static void put(Map<String, Object> map, String name, Object value) {
        if (value instanceof Instant instant) {
            map.put(name, instant.toString());
        } else if (value instanceof Enum<?> e) {
            map.put(name, e.name());
        } else if (value != null) {
            map.put(name, value);
        }
    }
}
