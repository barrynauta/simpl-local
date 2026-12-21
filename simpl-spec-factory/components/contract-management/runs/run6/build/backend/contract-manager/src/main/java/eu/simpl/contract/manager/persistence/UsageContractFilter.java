package eu.simpl.contract.manager.persistence;

import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Filters of the overview (D21), combined with AND; names match case-insensitively by 'contains'. */
public record UsageContractFilter(
        String contractNegotiationId,
        String resourceName,
        String providerName,
        LifecycleStatus lifecycleStatus,
        ProcessStatus processStatus) {

    String where(List<Object> params) {
        List<String> clauses = new ArrayList<>();
        if (contractNegotiationId != null) {
            clauses.add("contract_negotiation_id = ?");
            params.add(contractNegotiationId);
        }
        if (resourceName != null) {
            clauses.add("lower(resource_name) LIKE ? ESCAPE '\\'");
            params.add(likePattern(resourceName));
        }
        if (providerName != null) {
            clauses.add("lower(provider_name) LIKE ? ESCAPE '\\'");
            params.add(likePattern(providerName));
        }
        if (lifecycleStatus != null) {
            clauses.add("lifecycle_status = ?");
            params.add(lifecycleStatus.name());
        }
        if (processStatus != null) {
            clauses.add("process_status = ?");
            params.add(processStatus.name());
        }
        return clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
    }

    static String likePattern(String text) {
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
