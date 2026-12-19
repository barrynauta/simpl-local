package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.manager.domain.AvailableActions;
import eu.simpl.contract.manager.domain.UsageContract;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Wire representations. Fields without a value are left out (D21); dates are RFC 3339 UTC (D55). */
public final class Views {
    private Views() {}

    public static Map<String, Object> usageContract(UsageContract c, boolean canWrite, Map<String, Object> consent) {
        Map<String, Object> m = new LinkedHashMap<>();
        put(m, "contractNegotiationId", c.contractNegotiationId);
        put(m, "side", c.side);
        put(m, "contractAgreementId", c.contractAgreementId);
        put(m, "resourceDescriptionId", c.assetId);
        put(m, "resourceName", c.resourceName);
        put(m, "consumerId", c.consumerId);
        put(m, "consumerName", c.consumerName);
        put(m, "providerId", c.providerId);
        put(m, "providerName", c.providerName);
        put(m, "lifecycleStatus", c.lifecycleStatus);
        put(m, "processStatus", c.processStatus);
        put(m, "establishmentStatus", c.establishmentStatus);
        put(m, "offerStatus", c.offerStatus);
        put(m, "expirationDate", Times.format(c.expirationDate));
        put(m, "consumerSignatureDate", Times.format(c.consumerSignatureDate));
        put(m, "providerSignatureDate", Times.format(c.providerSignatureDate));
        if (c.validationResult != null) {
            Map<String, Object> v = new LinkedHashMap<>();
            put(v, "result", c.validationResult);
            put(v, "rejectionReason", c.rejectionReason);
            put(v, "detail", c.validationDetail);
            put(v, "validatedAt", Times.format(c.validatedAt));
            m.put("validation", v);
        }
        if (c.lastRequestAction != null) {
            Map<String, Object> r = new LinkedHashMap<>();
            put(r, "action", c.lastRequestAction);
            put(r, "reason", c.lastRequestReason);
            put(r, "requestedBy", c.lastRequestBy);
            put(r, "requestedDate", Times.format(c.lastRequestDate));
            m.put("lastRequest", r);
        }
        if (consent != null) {
            m.put("consentAssertion", consent);
        }
        m.put("availableActions", AvailableActions.of(c, canWrite, consent != null));
        put(m, "createdDate", Times.format(c.createdDate));
        put(m, "lastUpdatedDate", Times.format(c.lastUpdatedDate));
        return m;
    }

    /** ContractAgreementData of GET /agreements/{contractAgreementId}, with lifecycleStatus (D22). */
    public static Map<String, Object> agreement(UsageContract c) {
        Map<String, Object> m = new LinkedHashMap<>();
        put(m, "contractAgreementId", c.contractAgreementId);
        put(m, "contractDefinitionId", c.contractDefinitionId);
        put(m, "consumerSignatureDate", Times.format(c.consumerSignatureDate));
        put(m, "providerSignatureDate", Times.format(c.providerSignatureDate));
        put(m, "status", c.establishmentStatus);
        put(m, "contractNegotiationId", c.contractNegotiationId);
        put(m, "assetId", c.assetId);
        put(m, "providerId", c.providerId);
        put(m, "consumerId", c.consumerId);
        put(m, "contractOfferId", c.contractOfferId);
        put(m, "lifecycleStatus", c.lifecycleStatus);
        return m;
    }

    public static Map<String, Object> confirmation(
            String contractAgreementId, String contractDefinitionId, Object status) {
        Map<String, Object> m = new LinkedHashMap<>();
        put(m, "contractAgreementId", contractAgreementId);
        put(m, "contractDefinitionId", contractDefinitionId);
        put(m, "status", status);
        return m;
    }

    public static Map<String, Object> initiated(String contractNegotiationId) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("contractNegotiationId", contractNegotiationId);
        m.put("status", "INITIATED");
        return m;
    }

    public static Map<String, Object> page(List<?> items, int page, int size, long total) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("items", items);
        m.put("page", page);
        m.put("size", size);
        m.put("totalItems", total);
        return m;
    }

    static void put(Map<String, Object> m, String key, Object value) {
        if (value != null) {
            m.put(key, value instanceof Enum<?> e ? e.name() : value);
        }
    }
}
