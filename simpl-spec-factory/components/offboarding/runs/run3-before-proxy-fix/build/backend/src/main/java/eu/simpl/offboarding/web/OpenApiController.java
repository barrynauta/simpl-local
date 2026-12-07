package eu.simpl.offboarding.web;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/** Serves the decided contract as it is (D101) for the fuzz step and the documentation. */
@RestController
public class OpenApiController {
    @GetMapping("/v1/openapi.yaml")
    public ResponseEntity<byte[]> openapi() throws IOException {
        byte[] body = new ClassPathResource("static/v1/openapi.yaml").getContentAsByteArray();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("application/yaml")).body(body);
    }
}
