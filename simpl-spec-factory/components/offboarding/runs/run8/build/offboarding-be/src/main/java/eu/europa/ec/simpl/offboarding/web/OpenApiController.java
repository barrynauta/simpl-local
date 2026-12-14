package eu.europa.ec.simpl.offboarding.web;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the published OpenAPI document at a fixed public path (API-38). */
@RestController
public class OpenApiController {

    private final byte[] document;

    public OpenApiController() throws IOException {
        try (InputStream in = new ClassPathResource("openapi/offboarding-v1.yaml").getInputStream()) {
            document = in.readAllBytes();
        }
    }

    @GetMapping(RequestGateFilter.OPENAPI_PATH)
    public ResponseEntity<byte[]> openapi() {
        return ResponseEntity.ok().header("Content-Type", "application/yaml").body(document);
    }
}
