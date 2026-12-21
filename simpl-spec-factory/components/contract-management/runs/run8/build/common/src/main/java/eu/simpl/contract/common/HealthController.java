package eu.simpl.contract.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.LivenessState;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Health without credentials and without component details (E1, D52): overall, liveness and readiness. */
@RestController
public class HealthController {

    public static final String MEDIA_TYPE = "application/vnd.spring-boot.actuator.v3+json";

    private final ApplicationAvailability availability;
    private final DataSource dataSource;

    public HealthController(ApplicationAvailability availability, DataSource dataSource) {
        this.availability = availability;
        this.dataSource = dataSource;
    }

    @GetMapping(
            path = {"/health", "${contract.base-path}/health"},
            produces = {MEDIA_TYPE, "application/json"})
    public ResponseEntity<Map<String, Object>> health() {
        boolean live = availability.getLivenessState() == LivenessState.CORRECT;
        boolean ready = live && availability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC && storeAnswers();
        boolean up = live && ready;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", up ? "UP" : "DOWN");
        body.put("groups", List.of("liveness", "readiness"));
        return ResponseEntity.status(up ? 200 : 503)
                .header("Content-Type", MEDIA_TYPE)
                .body(body);
    }

    private boolean storeAnswers() {
        try (var connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }
}
