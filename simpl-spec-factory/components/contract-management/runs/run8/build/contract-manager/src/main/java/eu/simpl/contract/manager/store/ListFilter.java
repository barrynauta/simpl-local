package eu.simpl.contract.manager.store;

import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Filters of the overview (D21): exact id and statuses, case-insensitive contains on names.
 *
 * @param contractNegotiationId exact id
 * @param resourceName contains
 * @param providerName contains
 * @param lifecycleStatus exact
 * @param processStatus exact
 */
public record ListFilter(
        String contractNegotiationId,
        String resourceName,
        String providerName,
        LifecycleStatus lifecycleStatus,
        ProcessStatus processStatus) {

    Map<String, Object> toWhere(StringBuilder where) {
        Map<String, Object> params = new LinkedHashMap<>();
        if (contractNegotiationId != null) {
            where.append(" and contract_negotiation_id = :id");
            params.put("id", contractNegotiationId);
        }
        if (resourceName != null) {
            where.append(" and lower(resource_name) like :resourceName escape '\\'");
            params.put("resourceName", like(resourceName));
        }
        if (providerName != null) {
            where.append(" and lower(provider_name) like :providerName escape '\\'");
            params.put("providerName", like(providerName));
        }
        if (lifecycleStatus != null) {
            where.append(" and lifecycle_status = :lifecycle");
            params.put("lifecycle", lifecycleStatus.name());
        }
        if (processStatus != null) {
            where.append(" and process_status = :process");
            params.put("process", processStatus.name());
        }
        return params;
    }

    static String like(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
