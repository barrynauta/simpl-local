package eu.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProblemTypeTest {

    @Test
    void uriAndAccessors() {
        assertThat(ProblemType.INVALID_INPUT.uri()).isEqualTo("urn:problem-type:simpl:offboarding:invalidInput");
        assertThat(ProblemType.RESOURCE_IN_USE.code()).isEqualTo("resourceInUse");
        assertThat(ProblemType.RESOURCE_IN_USE.status()).isEqualTo(409);
        assertThat(ProblemType.PAYLOAD_TOO_LARGE.title()).isEqualTo("Payload too large");
    }

    @Test
    void forStatus() {
        assertThat(ProblemType.forStatus(400)).isEqualTo(ProblemType.INVALID_INPUT);
        assertThat(ProblemType.forStatus(401)).isEqualTo(ProblemType.AUTHENTICATION_REQUIRED);
        assertThat(ProblemType.forStatus(403)).isEqualTo(ProblemType.ACCESS_DENIED);
        assertThat(ProblemType.forStatus(404)).isEqualTo(ProblemType.RESOURCE_NOT_FOUND);
        assertThat(ProblemType.forStatus(405)).isEqualTo(ProblemType.METHOD_NOT_ALLOWED);
        assertThat(ProblemType.forStatus(406)).isEqualTo(ProblemType.NOT_ACCEPTABLE);
        assertThat(ProblemType.forStatus(409)).isEqualTo(ProblemType.INVALID_STATE);
        assertThat(ProblemType.forStatus(413)).isEqualTo(ProblemType.PAYLOAD_TOO_LARGE);
        assertThat(ProblemType.forStatus(415)).isEqualTo(ProblemType.UNSUPPORTED_MEDIA_TYPE);
        assertThat(ProblemType.forStatus(500)).isEqualTo(ProblemType.INTERNAL_ERROR);
        assertThat(ProblemType.forStatus(503)).isEqualTo(ProblemType.DEPENDENCY_UNAVAILABLE);
        assertThat(ProblemType.forStatus(502)).isEqualTo(ProblemType.INTERNAL_ERROR);
        assertThat(ProblemType.forStatus(418)).isEqualTo(ProblemType.INVALID_INPUT);
    }
}
