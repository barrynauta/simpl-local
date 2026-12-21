package eu.simpl.contract.manager.api;

import static eu.simpl.contract.manager.config.ManagerConfiguration.BASE;

import eu.simpl.contract.common.Times;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.store.UsageContractRepository;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Usage contract statistics for auditing (D24), monitoring key with scope 'statistics'. */
@RestController
public class ReportingController {

    private final UsageContractRepository contracts;
    private final Clock clock;

    public ReportingController(UsageContractRepository contracts, Clock clock) {
        this.contracts = contracts;
        this.clock = clock;
    }

    @GetMapping(BASE + "/reporting/contractStatistics")
    public Map<String, Object> statistics() {
        Map<EstablishmentStatus, Long> counts = contracts.countByEstablishment();
        List<Map<String, Object>> byStatus = java.util.Arrays.stream(EstablishmentStatus.values())
                .map(status -> {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("status", status.name());
                    entry.put("count", counts.get(status));
                    return entry;
                })
                .toList();
        Map<String, Object> answer = new LinkedHashMap<>();
        answer.put("usageContractsByStatus", byStatus);
        answer.put("generatedDate", Times.format(clock.instant()));
        return answer;
    }
}
