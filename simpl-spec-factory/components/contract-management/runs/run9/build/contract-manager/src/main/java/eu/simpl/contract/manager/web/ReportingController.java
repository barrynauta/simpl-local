package eu.simpl.contract.manager.web;

import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.store.UsageContractStore;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Usage contract statistics for auditing (D24, SIMPL-34633). */
@RestController
public class ReportingController {

    private final UsageContractStore store;
    private final Clock clock;

    public ReportingController(UsageContractStore store, Clock clock) {
        this.store = store;
        this.clock = clock;
    }

    @GetMapping("/contract/v1/reporting/contractStatistics")
    public Map<String, Object> statistics(@RequestParam MultiValueMap<String, String> query) {
        Paging.single(query, Set.of());
        Map<EstablishmentStatus, Long> counts = store.countByEstablishmentStatus();
        List<Map<String, Object>> byStatus = new ArrayList<>();
        for (EstablishmentStatus status : EstablishmentStatus.values()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("status", status.name());
            entry.put("count", counts.get(status));
            byStatus.add(entry);
        }
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("usageContractsByStatus", byStatus);
        v.put("generatedDate", clock.instant().toString());
        return v;
    }
}
