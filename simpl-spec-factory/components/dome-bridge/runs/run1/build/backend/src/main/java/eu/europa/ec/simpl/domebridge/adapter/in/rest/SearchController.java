package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.domebridge.adapter.in.rest.ApiOperation.Paths;
import eu.europa.ec.simpl.domebridge.application.DiscoveryService;
import eu.europa.ec.simpl.domebridge.application.SearchService;
import eu.europa.ec.simpl.domebridge.domain.DomeOffering;
import eu.europa.ec.simpl.domebridge.domain.SearchCriteria;
import eu.europa.ec.simpl.domebridge.domain.SearchResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** I3: the search and the search scope for the Query Mapper Adapter. */
@RestController
@RequestMapping(Paths.BASE)
class SearchController {

    private static final int MAX_TEXT = 500;
    private static final int MAX_FILTERS = 20;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;
    private static final long MAX_OFFSET = 10_000;

    private final SearchService search;
    private final DiscoveryService discovery;

    SearchController(SearchService search, DiscoveryService discovery) {
        this.search = search;
        this.discovery = discovery;
    }

    record SearchScopeStatus(boolean discoveryEnabled) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record DomeOfferingSummary(
            String id,
            String origin,
            String name,
            String description,
            String href,
            List<Map<String, Object>> providerContacts,
            Map<String, String> properties) {

        static DomeOfferingSummary of(DomeOffering offering) {
            return new DomeOfferingSummary(
                    offering.id(),
                    "DOME",
                    offering.name(),
                    offering.description(),
                    offering.href(),
                    offering.providerContacts(),
                    offering.properties());
        }
    }

    record SearchResultBody(
            List<DomeOfferingSummary> offerings, long total, int page, int size, List<String> unsupportedCriteria) {}

    @GetMapping(Paths.SEARCH_SCOPE)
    SearchScopeStatus getSearchScopeStatus() {
        return new SearchScopeStatus(discovery.isEnabled());
    }

    @PostMapping(Paths.SEARCHES)
    SearchResultBody searchDome(HttpServletRequest request) {
        JsonBody body = JsonBody.of(request);
        String text = body.optionalText("text", MAX_TEXT);
        Map<String, String> filters = body.textMap("filters", MAX_FILTERS, MAX_TEXT);
        int page = body.integer("page", 0, 0, Integer.MAX_VALUE);
        int size = body.integer("size", DEFAULT_SIZE, 1, MAX_SIZE);
        if ((long) page * size > MAX_OFFSET) {
            body.reject("page", "page times size must be at most " + MAX_OFFSET);
        }
        body.requireValid();

        SearchResult result = search.search(new SearchCriteria(text, filters, page, size));
        return new SearchResultBody(
                result.offerings().stream().map(DomeOfferingSummary::of).toList(),
                result.total(),
                result.page(),
                result.size(),
                result.unsupportedCriteria());
    }
}
