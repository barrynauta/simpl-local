package eu.europa.ec.simpl.domebridge.config;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** Deployment values of the DOME side: environments, quick-search attributes, limits in time (AD-09, D-E4). */
@ConfigurationProperties("dome")
public record DomeProperties(
        @DefaultValue List<Environment> environments,
        @DefaultValue List<String> quickSearchAttributes,
        @DefaultValue ExternalReference externalReference,
        @DefaultValue Search search,
        @DefaultValue Circuit circuit,
        @DefaultValue Publication publication) {

    private static final List<String> DEFAULT_QUICK_SEARCH =
            List.of("name", "description", "category.name", "productSpecification.name");

    public DomeProperties {
        environments = environments.stream()
                .filter(environment ->
                        environment.name() != null && !environment.name().isBlank())
                .toList();
        if (quickSearchAttributes.stream().allMatch(String::isBlank)) {
            quickSearchAttributes = DEFAULT_QUICK_SEARCH;
        }
    }

    /** The declared environment with this name, if any. */
    public Optional<Environment> environment(String name) {
        return environments.stream().filter(e -> e.name().equals(name)).findFirst();
    }

    /** A declared DOME environment; {@code tokenUrl} is null while DOME has published no token endpoint (O5). */
    public record Environment(String name, URI baseUrl, URI tokenUrl) {}

    /** The TMF620 attribute that holds the external reference (O6, D15). */
    public record ExternalReference(
            @DefaultValue("simplExternalReference") String attribute) {}

    /** Time limit and retries of a search (AD-05). */
    public record Search(
            @DefaultValue("5000") int timeoutMs,
            @DefaultValue("1") int retries) {}

    /** Circuit breaker values (AD-05). */
    public record Circuit(
            @DefaultValue("5") int failureThreshold,
            @DefaultValue("30") int openSeconds) {}

    /** Values of the persisted work items (AD-07, V21). */
    public record Publication(
            @DefaultValue("5000") int timeoutMs,
            @DefaultValue({"10", "30", "90"}) List<Integer> retryDelaysSeconds,
            @DefaultValue("120") int leaseSeconds,
            @DefaultValue("500") int pollMs,
            @DefaultValue("4") int workers) {

        public Duration lease() {
            return Duration.ofSeconds(leaseSeconds);
        }
    }
}
