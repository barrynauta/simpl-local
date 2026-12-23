package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.domebridge.adapter.in.rest.ApiOperation.Paths;
import eu.europa.ec.simpl.domebridge.application.DiscoveryService;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DiscoveryConfiguration;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** I1 and I2: the DOME environments and the discovery configuration. */
@RestController
@RequestMapping(Paths.BASE)
class DiscoveryController {

    private final DiscoveryService discovery;

    DiscoveryController(DiscoveryService discovery) {
        this.discovery = discovery;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record DomeEnvironment(String name, URI baseUrl, URI tokenUrl) {
        static DomeEnvironment of(DomeProperties.Environment environment) {
            return new DomeEnvironment(environment.name(), environment.baseUrl(), environment.tokenUrl());
        }
    }

    record DomeEnvironmentList(List<DomeEnvironment> items) {}

    record DiscoveryConfigurationBody(
            String environment,
            int version,
            String searchSchemaVersion,
            List<String> quickSearchAttributes,
            Instant updatedAt,
            String updatedBy) {}

    @GetMapping(Paths.ENVIRONMENTS)
    DomeEnvironmentList listDomeEnvironments() {
        return new DomeEnvironmentList(
                discovery.environments().stream().map(DomeEnvironment::of).toList());
    }

    @GetMapping(Paths.DISCOVERY)
    ResponseEntity<DiscoveryConfigurationBody> getDiscoveryConfiguration() {
        return answer(HttpStatus.OK, discovery.get());
    }

    @PutMapping(Paths.DISCOVERY)
    ResponseEntity<DiscoveryConfigurationBody> putDiscoveryConfiguration(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        JsonBody body = JsonBody.of(request);
        String environment = body.requiredText("environment", Integer.MAX_VALUE);
        body.requireValid();
        DiscoveryService.Stored stored = discovery.put(environment, ifMatch, RequestFacts.user(request));
        return answer(stored.created() ? HttpStatus.CREATED : HttpStatus.OK, stored.configuration());
    }

    @DeleteMapping(Paths.DISCOVERY)
    ResponseEntity<Void> deleteDiscoveryConfiguration(
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        discovery.remove(ifMatch);
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<DiscoveryConfigurationBody> answer(HttpStatus status, DiscoveryConfiguration configuration) {
        return ResponseEntity.status(status)
                .eTag(Integer.toString(configuration.version()))
                .body(new DiscoveryConfigurationBody(
                        configuration.environment(),
                        configuration.version(),
                        configuration.searchSchemaVersion(),
                        discovery.quickSearchAttributes(),
                        configuration.updatedAt(),
                        configuration.updatedBy()));
    }
}
