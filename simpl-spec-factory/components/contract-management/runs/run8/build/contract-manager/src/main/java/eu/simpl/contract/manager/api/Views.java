package eu.simpl.contract.manager.api;

import eu.simpl.contract.common.Caller;
import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.domain.AvailableAction;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.LifecycleRules;
import eu.simpl.contract.manager.domain.LifecycleState;
import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.OfferStatus;
import eu.simpl.contract.manager.domain.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The wire forms of the usage contract (D21, D22, D36); fields without a value are left out. */
final class Views {

    private Views() {}

    /**
     * The UsageContract schema of D21.
     *
     * @param c the record
     * @param caller the caller, for availableActions
     * @param consent consent assertion read live (D23), may be null
     * @return the JSON object
     */
    static Map<String, Object> usageContract(UsageContract c, Caller caller, Map<String, String> consent) {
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
        put(v, "expirationDate", Times.format(c.expirationDate));
        put(v, "consumerSignatureDate", Times.format(c.consumerSignatureDate));
        put(v, "providerSignatureDate", Times.format(c.providerSignatureDate));
        if (c.validationResult != null) {
            Map<String, Object> validation = new LinkedHashMap<>();
            put(validation, "result", c.validationResult);
            put(validation, "rejectionReason", c.rejectionReason);
            put(validation, "detail", c.validationDetail);
            put(validation, "validatedAt", Times.format(c.validatedAt));
            v.put("validation", validation);
        }
        if (c.lastRequestAction != null) {
            Map<String, Object> request = new LinkedHashMap<>();
            put(request, "action", c.lastRequestAction);
            put(request, "reason", c.lastRequestReason);
            put(request, "requestedBy", c.lastRequestBy);
            put(request, "requestedDate", Times.format(c.lastRequestDate));
            v.put("lastRequest", request);
        }
        if (consent != null) {
            v.put("consentAssertion", consent);
        }
        v.put("availableActions", availableActions(c, caller, consent != null));
        put(v, "createdDate", Times.format(c.createdDate));
        put(v, "lastUpdatedDate", Times.format(c.lastUpdatedDate));
        return v;
    }

    static List<AvailableAction> availableActions(UsageContract c, Caller caller, boolean consentPresent) {
        List<AvailableAction> actions = new ArrayList<>();
        if (caller == null || !caller.canWrite()) {
            return actions;
        }
        if (c.side == Side.CONSUMER
                && c.lifecycleStatus == LifecycleStatus.PENDING
                && c.offerStatus == OfferStatus.CREATED) {
            actions.add(AvailableAction.ACCEPT_OFFER);
            actions.add(AvailableAction.REJECT_OFFER);
        }
        if (c.establishmentStatus == EstablishmentStatus.FINALIZED) {
            actions.addAll(
                    LifecycleRules.lifecycleActions(c.side, new LifecycleState(c.lifecycleStatus, c.processStatus)));
        }
        if (c.side == Side.PROVIDER && consentPresent) {
            actions.add(AvailableAction.UPDATE_CONSENT);
        }
        return actions;
    }

    /**
     * ContractAgreementData, with lifecycleStatus added (D22).
     *
     * @param c the record
     * @return the JSON object
     */
    static Map<String, Object> agreement(UsageContract c) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractAgreementId", c.contractAgreementId);
        put(v, "contractDefinitionId", c.contractDefinitionId);
        put(v, "consumerSignatureDate", Times.format(c.consumerSignatureDate));
        put(v, "providerSignatureDate", Times.format(c.providerSignatureDate));
        put(v, "status", c.establishmentStatus);
        put(v, "contractNegotiationId", c.contractNegotiationId);
        put(v, "assetId", c.assetId);
        put(v, "providerId", c.providerId);
        put(v, "consumerId", c.consumerId);
        put(v, "contractOfferId", c.contractOfferId);
        put(v, "lifecycleStatus", c.lifecycleStatus);
        return v;
    }

    static Map<String, Object> confirmation(UsageContract c, EstablishmentStatus status) {
        return confirmation(c, c.contractDefinitionId, status);
    }

    /**
     * ConfirmationResponse of the input OpenAPI: contractAgreementId, contractDefinitionId and status are
     * required. A Consumer-side record may not know its definition id; the addressed one is answered then.
     */
    static Map<String, Object> confirmation(UsageContract c, String contractDefinitionId, EstablishmentStatus status) {
        Map<String, Object> v = new LinkedHashMap<>();
        put(v, "contractAgreementId", c.contractAgreementId);
        put(v, "contractDefinitionId", c.contractDefinitionId != null ? c.contractDefinitionId : contractDefinitionId);
        v.put("status", status.name());
        return v;
    }

    static Map<String, Object> initiated(String contractNegotiationId) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("contractNegotiationId", contractNegotiationId);
        v.put("status", "INITIATED");
        return v;
    }

    static Map<String, Object> page(List<?> items, int page, int size, long total) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("items", items);
        v.put("page", page);
        v.put("size", size);
        v.put("totalItems", total);
        return v;
    }

    private static void put(Map<String, Object> map, String key, Object value) {
        if (value != null) {
            map.put(key, value instanceof Enum<?> e ? e.name() : value.toString());
        }
    }
}
