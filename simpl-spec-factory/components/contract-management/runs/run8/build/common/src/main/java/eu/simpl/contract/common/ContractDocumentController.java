package eu.simpl.contract.common;

import java.io.IOException;
import java.io.InputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Serves the decided OpenAPI (and AsyncAPI where present) of the service, as built. */
@RestController
public class ContractDocumentController {

    @GetMapping("${contract.base-path}/openapi.yaml")
    public ResponseEntity<byte[]> openApi() throws IOException {
        return yaml("openapi/openapi.yaml");
    }

    @GetMapping("${contract.base-path}/asyncapi.yaml")
    public ResponseEntity<byte[]> asyncApi() throws IOException {
        return yaml("openapi/asyncapi.yaml");
    }

    private static ResponseEntity<byte[]> yaml(String path) throws IOException {
        ClassPathResource resource = new ClassPathResource(path);
        if (!resource.exists()) {
            throw ApiException.notFound("No document at this path");
        }
        try (InputStream in = resource.getInputStream()) {
            return ResponseEntity.ok()
                    .header("Content-Type", "application/yaml")
                    .body(in.readAllBytes());
        }
    }
}
