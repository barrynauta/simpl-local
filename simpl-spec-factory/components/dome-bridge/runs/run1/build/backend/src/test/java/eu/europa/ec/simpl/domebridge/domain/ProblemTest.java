package eu.europa.ec.simpl.domebridge.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProblemTest {

    @Test
    @DisplayName("AD-10: a problem carries its type, its fields and when to come back")
    void problems() {
        assertThat(new ProblemException(ProblemType.NOT_FOUND)).hasMessage("No such resource");
        assertThat(new ProblemException(ProblemType.NOT_FOUND, "detail")).hasMessage("detail");
        ProblemException bad = ProblemException.badRequest("size", "too big");
        assertThat(bad.type()).isEqualTo(ProblemType.BAD_REQUEST);
        assertThat(bad.invalidParams()).containsExactly(new InvalidParam("size", "too big"));
        ProblemException mapping = ProblemException.mappingFailed(List.of(new InvalidParam("provider", "missing")));
        assertThat(mapping.type()).isEqualTo(ProblemType.MAPPING_FAILED);
        ProblemException open = ProblemException.circuitOpen(12);
        assertThat(open.type()).isEqualTo(ProblemType.DOME_UNAVAILABLE);
        assertThat(open.retryAfterSeconds()).isEqualTo(12);
        assertThat(ProblemType.NOT_FOUND.urn()).isEqualTo("urn:problem-type:simpl:domeBridge:notFound");
        assertThat(ProblemType.NOT_FOUND.status()).isEqualTo(404);
    }

    @Test
    @DisplayName("D24: a discovery configuration starts at version 1 and counts up")
    void discoveryConfiguration() {
        DiscoveryConfiguration first = DiscoveryConfiguration.enable("sandbox", "1.0", Instant.EPOCH, "fm1");
        assertThat(first.version()).isEqualTo(1);
        assertThat(first.changeEnvironment("other", Instant.MAX, "fm2"))
                .isEqualTo(new DiscoveryConfiguration("other", 2, "1.0", Instant.MAX, "fm2"));
    }

    @Test
    @DisplayName("D14: the fields and actions the work depends on")
    void schemaAndActions() {
        DomeSchema schema =
                new DomeSchema(DomeSchemaType.DOME_SEARCH, "1.0", List.of(new DomeSchema.Field("name", "string")));
        assertThat(schema.hasField("name")).isTrue();
        assertThat(schema.hasField("colour")).isFalse();
        assertThat(WorkItem.Kind.ALIGN.action()).isEqualTo("alignOffering");
    }
}
