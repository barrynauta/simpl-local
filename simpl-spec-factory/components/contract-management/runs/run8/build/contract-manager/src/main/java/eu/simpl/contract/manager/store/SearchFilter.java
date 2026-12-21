package eu.simpl.contract.manager.store;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Exact-match filters of the existence check (D11) and of POST /agreements/search (D46).
 *
 * @param consumerId Consumer
 * @param assetId resource (assetId)
 * @param providerId Provider
 * @param contractDefinitionId contract definition
 * @param contractAgreementId contract agreement
 */
public record SearchFilter(
        String consumerId, String assetId, String providerId, String contractDefinitionId, UUID contractAgreementId) {

    Map<String, Object> toWhere(StringBuilder where) {
        Map<String, Object> params = new LinkedHashMap<>();
        add(where, params, "consumer_id", "consumerId", consumerId);
        add(where, params, "asset_id", "assetId", assetId);
        add(where, params, "provider_id", "providerId", providerId);
        add(where, params, "contract_definition_id", "contractDefinitionId", contractDefinitionId);
        add(where, params, "contract_agreement_id", "contractAgreementId", contractAgreementId);
        return params;
    }

    private static void add(StringBuilder where, Map<String, Object> params, String column, String name, Object value) {
        if (value != null) {
            where.append(" and ").append(column).append(" = :").append(name);
            params.put(name, value);
        }
    }
}
