package eu.europa.ec.simpl.schemamanager.api;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the decided OpenAPI of this build at a fixed path (/v1/openapi.yaml), without authentication. */
@RestController
public class OpenApiController {

    private final byte[] document;

    /**
     * Reads the contract from the class path once.
     *
     * @throws IOException when the contract is missing from the build
     */
    public OpenApiController() throws IOException {
        try (InputStream in = new ClassPathResource("openapi/schema_openapi.yaml").getInputStream()) {
            this.document = in.readAllBytes();
        }
    }

    @GetMapping(value = "/openapi.yaml", produces = "application/yaml")
    public ResponseEntity<byte[]> openApi() {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/yaml"))
                .cacheControl(CacheControl.noCache())
                .body(document);
    }
}
