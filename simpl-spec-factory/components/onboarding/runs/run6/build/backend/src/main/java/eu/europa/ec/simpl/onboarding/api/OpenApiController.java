package eu.europa.ec.simpl.onboarding.api;

import java.io.IOException;
import java.io.InputStream;
import java.util.Set;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Serves the published contracts at fixed paths, /openapi/{name}.yaml, as application/yaml. */
@RestController
public class OpenApiController {

    private static final MediaType YAML = MediaType.parseMediaType("application/yaml");
    private static final Set<String> NAMES = Set.of("onboarding-v1", "onboarding-tier1-v2", "applicationinfo-v1");

    /**
     * Returns one contract file.
     *
     * @param name the file name without extension
     * @return the file
     * @throws IOException when the packaged file cannot be read
     * @throws eu.europa.ec.simpl.onboarding.error.ApiException 404 for an unknown name
     */
    @GetMapping("/openapi/{name}.yaml")
    public ResponseEntity<byte[]> contract(@PathVariable String name) throws IOException {
        if (!NAMES.contains(name)) {
            throw eu.europa.ec.simpl.onboarding.error.ApiException.notFound("Contract " + name);
        }
        try (InputStream in = new ClassPathResource("static/openapi/" + name + ".yaml").getInputStream()) {
            return ResponseEntity.ok().contentType(YAML).body(in.readAllBytes());
        }
    }
}
