package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.PageResponse;
import eu.simpl.contract.common.Paging;
import eu.simpl.contract.manager.client.PartyClient;
import eu.simpl.contract.manager.domain.EstablishmentStatus;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.persistence.UsageContractFilter;
import eu.simpl.contract.manager.persistence.UsageContractRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Reads: overview, details with the live consent assertion, billing search and statistics (D21, D23, D24, D46). */
@Service
public class QueryService {

    private static final Logger LOG = LoggerFactory.getLogger(QueryService.class);

    private final UsageContractRepository repository;
    private final PartyClient parties;
    private final Clock clock;

    public QueryService(UsageContractRepository repository, PartyClient parties, Clock clock) {
        this.repository = repository;
        this.parties = parties;
        this.clock = clock;
    }

    public PageResponse<Map<String, Object>> list(UsageContractFilter filter, Paging paging, boolean canWrite) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (UsageContract c : repository.list(filter, paging.size(), paging.offset())) {
            items.add(Views.usageContract(c, null, c.availableActions(canWrite, false)));
        }
        return new PageResponse<>(items, paging.page(), paging.size(), repository.count(filter));
    }

    public Map<String, Object> details(String negotiationId, boolean canWrite) {
        UsageContract c = repository.find(negotiationId).orElseThrow(() -> ApiException.notFound("Usage contract"));
        Map<String, Object> consent = c.isProvider() ? consent(negotiationId) : null;
        return Views.usageContract(c, consent, c.availableActions(canWrite, consent != null));
    }

    Map<String, Object> consent(String negotiationId) {
        try {
            Optional<PartyClient.ConsentAssertion> found = parties.consentAssertion(negotiationId);
            if (found.isEmpty()) {
                return null;
            }
            Map<String, Object> consent = new LinkedHashMap<>();
            consent.put("consentAssertionId", found.get().consentAssertionId());
            if (found.get().status() != null) {
                consent.put("status", found.get().status());
            }
            consent.put("manageUrl", parties.manageUrl(found.get().consentAssertionId()));
            return consent;
        } catch (RuntimeException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", negotiationId)
                    .log("Consent Management unavailable; details returned without the consent assertion");
            return null;
        }
    }

    public PageResponse<Map<String, Object>> activeAgreements(Map<String, String> filters, Paging paging) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (UsageContract c : repository.activeProvider(filters, paging.size(), paging.offset())) {
            items.add(Views.searchItem(c));
        }
        return new PageResponse<>(items, paging.page(), paging.size(), repository.countActiveProvider(filters));
    }

    public Map<String, Object> statistics() {
        List<Map<String, Object>> byStatus = new ArrayList<>();
        Map<EstablishmentStatus, Long> counts = repository.countByEstablishment();
        for (EstablishmentStatus status : EstablishmentStatus.values()) {
            byStatus.add(Map.of("status", status.name(), "count", counts.getOrDefault(status, 0L)));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("usageContractsByStatus", byStatus);
        body.put("generatedDate", clock.instant().toString());
        return body;
    }
}
