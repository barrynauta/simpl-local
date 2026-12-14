package eu.europa.ec.simpl.offboarding.store;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxRowTest {

    @Test
    void exposesAllComponents() {
        UUID attemptId = UUID.randomUUID();
        UUID participantId = UUID.randomUUID();
        UUID eventId = UUID.randomUUID();

        OutboxRow row = new OutboxRow(attemptId, participantId, "QUEUED", "a@example.test", "subject", "body", eventId);

        assertThat(row.attemptId()).isEqualTo(attemptId);
        assertThat(row.participantId()).isEqualTo(participantId);
        assertThat(row.state()).isEqualTo("QUEUED");
        assertThat(row.recipient()).isEqualTo("a@example.test");
        assertThat(row.subject()).isEqualTo("subject");
        assertThat(row.body()).isEqualTo("body");
        assertThat(row.eventId()).isEqualTo(eventId);
    }
}
