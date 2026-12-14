package eu.europa.ec.simpl.offboarding.observability;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AttemptLogServiceTest {

    @Test
    void logsFullRecord() {
        AttemptLogService service = new AttemptLogService();
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("id", "attempt-1");
        record.put("participantId", "participant-1");
        record.put("result", "COMPLETED");
        service.logAttempt(record);
    }

    @Test
    void logsRecordWithMissingMembers() {
        AttemptLogService service = new AttemptLogService();
        service.logAttempt(Map.of());
    }

    @Test
    void markerIsConfigured() {
        assertThat(AttemptLogService.OFFBOARDING.getName()).isEqualTo("OFFBOARDING");
    }
}
