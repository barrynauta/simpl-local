package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.text.Times;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import eu.simpl.contract.manager.domain.Enums.EstablishmentStatus;
import eu.simpl.contract.manager.domain.Enums.Side;
import eu.simpl.contract.manager.domain.UsageContract;
import eu.simpl.contract.manager.neighbour.Neighbours;
import eu.simpl.contract.manager.store.ContractStore;
import eu.simpl.contract.manager.store.ContractStore.ListFilter;
import eu.simpl.contract.manager.store.ContractStore.Page;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

/** Reads: overview and details (D21, D23), connector reads (D19, D22, D46) and statistics (D24). */
@Service
public class QueryService {
    private static final Logger LOG = LoggerFactory.getLogger(QueryService.class);
    private final ContractStore store;
    private final Neighbours neighbours;
    private final Settings settings;

    public QueryService(ContractStore store, Neighbours neighbours, Settings settings) {
        this.store = store;
        this.neighbours = neighbours;
        this.settings = settings;
    }

    public Map<String, Object> list(ListFilter filter, int page, int size, boolean canWrite) {
        Page<UsageContract> p = store.list(filter, page, size);
        List<Map<String, Object>> items = new ArrayList<>();
        for (UsageContract c : p.items()) {
            items.add(Views.usageContract(c, canWrite, null));
        }
        return Views.page(items, page, size, p.totalItems());
    }

    public Map<String, Object> details(String id, boolean canWrite) {
        UsageContract c = store.find(id)
                .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractNegotiationId."));
        return Views.usageContract(c, canWrite, c.side == Side.PROVIDER ? consent(id) : null);
    }

    /** D23: read live; Consent Management down degrades the details (ARCH-35). */
    Map<String, Object> consent(String id) {
        try {
            Optional<JsonNode> a = neighbours.consentAssertion(id);
            if (a.isEmpty()) {
                return null;
            }
            String assertionId = CredentialChecks.text(a.get(), "consentAssertionId");
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("consentAssertionId", assertionId);
            Views.put(m, "status", CredentialChecks.text(a.get(), "status"));
            m.put("manageUrl", settings.consentUiUrl + "/consentAssertions/" + assertionId);
            return m;
        } catch (DependencyException e) {
            LOG.atWarn()
                    .addKeyValue("contractNegotiationId", id)
                    .log("Consent Management unavailable; details without consentAssertion");
            return null;
        }
    }

    public Map<String, Object> agreement(String agreementId) {
        return Views.agreement(byAgreement(agreementId));
    }

    /** GET .../file: the Provider's usage contract VC (D19, D40, D54). */
    public String file(String agreementId) {
        UsageContract c = byAgreement(agreementId);
        if (c.providerCredential == null) {
            throw ApiException.notFound("No signed usage contract exists yet for this contractAgreementId.");
        }
        return c.providerCredential;
    }

    private UsageContract byAgreement(String agreementId) {
        return store.findByAgreement(agreementId)
                .orElseThrow(() -> ApiException.notFound("No usage contract exists for this contractAgreementId."));
    }

    /** D46: Provider-side active usage contracts for billing. */
    public Map<String, Object> searchActive(Map<String, String> filters, int page, int size) {
        Page<UsageContract> p = store.searchActive(filters, page, size);
        List<Map<String, Object>> items = new ArrayList<>();
        for (UsageContract c : p.items()) {
            Map<String, Object> m = new LinkedHashMap<>();
            Views.put(m, "contractAgreementId", c.contractAgreementId);
            Views.put(m, "consumerId", c.consumerId);
            items.add(m);
        }
        return Views.page(items, page, size, p.totalItems());
    }

    /** D24: counts by establishment status, always five entries. */
    public Map<String, Object> statistics() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<EstablishmentStatus, Long> e :
                store.countByEstablishment().entrySet()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("status", e.getKey().name());
            r.put("count", e.getValue());
            rows.add(r);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("usageContractsByStatus", rows);
        m.put("generatedDate", Times.format(Times.now()));
        return m;
    }
}
