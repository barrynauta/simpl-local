package eu.europa.ec.simpl.schemamanager.api;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the decided OpenAPI description at a fixed path: GET /v1/openapi.yaml. */
@RestController
public class OpenApiController {

    private final byte[] document;

    /**
     * @throws IOException when the bundled document is missing
     */
    public OpenApiController() throws IOException {
        try (InputStream in = new ClassPathResource("openapi/openapi.yaml").getInputStream()) {
            document = in.readAllBytes();
        }
    }

    /** @return the OpenAPI document */
    @GetMapping("/openapi.yaml")
    public ResponseEntity<byte[]> openApi() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/yaml;charset=UTF-8"))
                .body(document);
    }
}
