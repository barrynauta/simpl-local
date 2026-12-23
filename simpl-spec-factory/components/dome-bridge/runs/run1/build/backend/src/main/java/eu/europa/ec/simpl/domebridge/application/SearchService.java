package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.DiscoveryConfigurationRepository;
import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DiscoveryConfiguration;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.domain.ProblemException;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import eu.europa.ec.simpl.domebridge.domain.SearchCriteria;
import eu.europa.ec.simpl.domebridge.domain.SearchResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

/** Searches DOME for the Query Mapper Adapter; nothing is stored (BP-DOME.04, DOME-R08). */
@Service
public class SearchService {

    private final DiscoveryConfigurationRepository configurations;
    private final SchemaService schemas;
    private final DomeCatalogue dome;
    private final DomeProperties properties;

    public SearchService(
            DiscoveryConfigurationRepository configurations,
            SchemaService schemas,
            DomeCatalogue dome,
            DomeProperties properties) {
        this.configurations = configurations;
        this.schemas = schemas;
        this.dome = dome;
        this.properties = properties;
    }

    /**
     * Searches with the criteria DOME can take and names the others (DOME-R27).
     *
     * @throws ProblemException discoveryNotEnabled, schemaNotLoaded, domeError or domeUnavailable
     */
    public SearchResult search(SearchCriteria criteria) {
        DiscoveryConfiguration configuration =
                configurations.find().orElseThrow(() -> new ProblemException(ProblemType.DISCOVERY_NOT_ENABLED));
        DomeProperties.Environment environment = properties
                .environment(configuration.environment())
                .orElseThrow(() -> new IllegalStateException(
                        "DOME environment " + configuration.environment() + " is no longer declared"));
        DomeSchema schema = schemas.require(DomeSchemaType.DOME_SEARCH);

        Map<String, String> supported = new LinkedHashMap<>(criteria.filters());
        supported.keySet().removeIf(field -> !schema.hasField(field));
        List<String> unsupported = criteria.filters().keySet().stream()
                .filter(field -> !schema.hasField(field))
                .toList();
        SearchCriteria query = new SearchCriteria(criteria.text(), supported, criteria.page(), criteria.size());
        try {
            DomeCatalogue.Page page = dome.search(environment, query, schema);
            return new SearchResult(page.offerings(), page.total(), criteria.page(), criteria.size(), unsupported);
        } catch (DomeException e) {
            throw DomeProblems.of(e);
        }
    }
}
