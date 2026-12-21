package eu.simpl.contract.manager.web;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the decided OpenAPI document of the Contract Manager at a fixed path. */
@RestController
public class OpenApiController {

    @GetMapping("/contract/v1/openapi.yaml")
    public ResponseEntity<byte[]> openapi() throws IOException {
        try (InputStream in = new ClassPathResource("openapi.yaml").getInputStream()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/yaml"))
                    .body(in.readAllBytes());
        }
    }
}
