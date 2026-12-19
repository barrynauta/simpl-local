package eu.simpl.contract.common;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import org.springframework.boot.health.actuate.endpoint.HealthEndpoint;
import org.springframework.boot.health.contributor.Status;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Health without credentials and without details (E1, D52) and the served API documents. */
@RestController
public class PublicController {

    static final MediaType ACTUATOR = MediaType.parseMediaType("application/vnd.spring-boot.actuator.v3+json");
    private static final List<String> DOCUMENTS = List.of("openapi.yaml", "asyncapi.yaml");

    private final HealthEndpoint health;

    public PublicController(HealthEndpoint health) {
        this.health = health;
    }

    @GetMapping({"/health", "${app.base-path}/health"})
    @OperationSpec
    public ResponseEntity<Map<String, Object>> health() {
        Status status = health.health().getStatus();
        boolean up = Status.UP.equals(status);
        return ResponseEntity.status(up ? 200 : 503)
                .contentType(ACTUATOR)
                .body(Map.of("status", up ? "UP" : "DOWN", "groups", List.of("liveness", "readiness")));
    }

    @GetMapping("${app.base-path}/{document:openapi\\.yaml|asyncapi\\.yaml}")
    public ResponseEntity<byte[]> document(@PathVariable String document) throws IOException {
        ClassPathResource resource = new ClassPathResource("api/" + document);
        if (!DOCUMENTS.contains(document) || !resource.exists()) {
            throw ApiException.notFound("Document");
        }
        try (InputStream in = resource.getInputStream()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/yaml"))
                    .body(in.readAllBytes());
        }
    }
}
