package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.UsageContract;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Wire views of the usage contract; fields without a value are left out (D21, D55). */
public final class Views {

    private Views() {}

    public static Map<String, Object> usageContract(
            UsageContract c, Map<String, Object> consent, List<String> actions) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractNegotiationId", c.getContractNegotiationId());
        put(v, "side", c.getSide());
        put(v, "contractAgreementId", c.getContractAgreementId());
        put(v, "resourceDescriptionId", c.getAssetId());
        put(v, "resourceName", c.getResourceName());
        put(v, "consumerId", c.getConsumerId());
        put(v, "consumerName", c.getConsumerName());
        put(v, "providerId", c.getProviderId());
        put(v, "providerName", c.getProviderName());
        put(v, "lifecycleStatus", c.getLifecycleStatus());
        put(v, "processStatus", c.getProcessStatus());
        put(v, "establishmentStatus", c.getEstablishmentStatus());
        put(v, "offerStatus", c.getOfferStatus());
        put(v, "expirationDate", c.getExpirationDate());
        put(v, "consumerSignatureDate", c.getConsumerSignatureDate());
        put(v, "providerSignatureDate", c.getProviderSignatureDate());
        if (c.getValidationResult() != null) {
            Map<String, Object> validation = new LinkedHashMap<>();
            put(validation, "result", c.getValidationResult());
            put(validation, "rejectionReason", c.getRejectionReason());
            put(validation, "detail", c.getValidationDetail());
            put(validation, "validatedAt", c.getValidatedAt());
            v.put("validation", validation);
        }
        if (c.getLastRequestAction() != null) {
            Map<String, Object> last = new LinkedHashMap<>();
            put(last, "action", c.getLastRequestAction());
            put(last, "reason", c.getLastRequestReason());
            put(last, "requestedBy", c.getLastRequestBy());
            put(last, "requestedDate", c.getLastRequestDate());
            v.put("lastRequest", last);
        }
        if (consent != null) {
            v.put("consentAssertion", consent);
        }
        v.put("availableActions", actions);
        put(v, "createdDate", c.getCreatedDate());
        put(v, "lastUpdatedDate", c.getLastUpdatedDate());
        return v;
    }

    /** ContractAgreementData of GET /agreements/{contractAgreementId}, with lifecycleStatus (D22). */
    public static Map<String, Object> agreement(UsageContract c) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractAgreementId", c.getContractAgreementId());
        put(v, "contractDefinitionId", c.getContractDefinitionId());
        put(v, "consumerSignatureDate", c.getConsumerSignatureDate());
        put(v, "providerSignatureDate", c.getProviderSignatureDate());
        put(v, "status", c.getEstablishmentStatus());
        put(v, "contractNegotiationId", c.getContractNegotiationId());
        put(v, "assetId", c.getAssetId());
        put(v, "providerId", c.getProviderId());
        put(v, "consumerId", c.getConsumerId());
        put(v, "contractOfferId", c.getContractOfferId());
        put(v, "lifecycleStatus", c.getLifecycleStatus());
        return v;
    }

    /** ContractSearchItem of POST /agreements/search (D46). */
    public static Map<String, Object> searchItem(UsageContract c) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractAgreementId", c.getContractAgreementId());
        put(v, "consumerId", c.getConsumerId());
        put(v, "contractDefinitionId", c.getContractDefinitionId());
        put(v, "contractNegotiationId", c.getContractNegotiationId());
        put(v, "assetId", c.getAssetId());
        put(v, "providerId", c.getProviderId());
        put(v, "lifecycleStatus", c.getLifecycleStatus());
        return v;
    }

    static void put(Map<String, Object> map, String key, Object value) {
        if (value instanceof Instant instant) {
            map.put(key, instant.toString());
        } else if (value instanceof Enum<?> e) {
            map.put(key, e.name());
        } else if (value != null) {
            map.put(key, value);
        }
    }
}
