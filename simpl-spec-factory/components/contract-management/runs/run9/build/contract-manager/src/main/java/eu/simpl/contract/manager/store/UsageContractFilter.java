package eu.simpl.contract.manager.store;

import eu.simpl.contract.manager.domain.LifecycleStatus;
import eu.simpl.contract.manager.domain.ProcessStatus;

/** The filters of GET /usageContracts (D21), combined with AND. */
public record UsageContractFilter(
        String contractNegotiationId,
        String resourceName,
        String providerName,
        LifecycleStatus lifecycleStatus,
        ProcessStatus processStatus) {}
