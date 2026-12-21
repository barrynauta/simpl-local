package eu.simpl.contract.common.web;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the decided OpenAPI (and AsyncAPI) documents of the service at fixed paths. */
@RestController
public class OpenApiController {
    @GetMapping("${app.base-path}/openapi.yaml")
    public ResponseEntity<byte[]> openapi() throws IOException {
        return yaml("api/openapi.yaml");
    }

    @GetMapping("${app.base-path}/asyncapi.yaml")
    public ResponseEntity<byte[]> asyncapi() throws IOException {
        return yaml("api/asyncapi.yaml");
    }

    private ResponseEntity<byte[]> yaml(String path) throws IOException {
        ClassPathResource r = new ClassPathResource(path);
        if (!r.exists()) {
            throw ApiException.notFound(Messages.NO_PATH);
        }
        try (InputStream in = r.getInputStream()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/yaml"))
                    .body(in.readAllBytes());
        }
    }
}
