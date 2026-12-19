package eu.simpl.contract.common.web;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /health and GET &lt;base&gt;/health without credentials (E1, D52): the overall status and the groups only, no
 * component details. Readiness needs the store.
 */
@RestController
public class HealthController {
    public static final MediaType ACTUATOR = MediaType.parseMediaType("application/vnd.spring-boot.actuator.v3+json");
    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping({"/health", "${app.base-path}/health"})
    public ResponseEntity<Map<String, Object>> health() {
        boolean up = storeUp();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", up ? "UP" : "DOWN");
        body.put("groups", List.of("liveness", "readiness"));
        return ResponseEntity.status(up ? 200 : 503).contentType(ACTUATOR).body(body);
    }

    @GetMapping("/health/liveness")
    public ResponseEntity<Map<String, Object>> liveness() {
        return ResponseEntity.ok().contentType(ACTUATOR).body(Map.of("status", "UP"));
    }

    boolean storeUp() {
        try {
            Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
            return one != null && one == 1;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
