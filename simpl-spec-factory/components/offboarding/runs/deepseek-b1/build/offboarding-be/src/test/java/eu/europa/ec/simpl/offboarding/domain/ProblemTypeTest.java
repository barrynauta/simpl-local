package eu.europa.ec.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProblemTypeTest {

    @Test
    void everyProblemTypeBuildsItsUrn() {
        assertThat(ProblemType.INVALID_INPUT.urn()).isEqualTo("urn:problem-type:simpl:offboarding:invalidInput");
        assertThat(ProblemType.AUTHENTICATION_REQUIRED.urn())
                .isEqualTo("urn:problem-type:simpl:offboarding:authenticationRequired");
        assertThat(ProblemType.ACCESS_DENIED.urn()).isEqualTo("urn:problem-type:simpl:offboarding:accessDenied");
        assertThat(ProblemType.RESOURCE_NOT_FOUND.urn())
                .isEqualTo("urn:problem-type:simpl:offboarding:resourceNotFound");
        assertThat(ProblemType.NOT_ACCEPTABLE.urn()).isEqualTo("urn:problem-type:simpl:offboarding:notAcceptable");
        assertThat(ProblemType.METHOD_NOT_ALLOWED.urn())
                .isEqualTo("urn:problem-type:simpl:offboarding:methodNotAllowed");
        assertThat(ProblemType.INVALID_STATE.urn()).isEqualTo("urn:problem-type:simpl:offboarding:invalidState");
        assertThat(ProblemType.RESOURCE_IN_USE.urn()).isEqualTo("urn:problem-type:simpl:offboarding:resourceInUse");
        assertThat(ProblemType.SAME_OPERATOR.urn()).isEqualTo("urn:problem-type:simpl:offboarding:sameOperator");
        assertThat(ProblemType.PAYLOAD_TOO_LARGE.urn()).isEqualTo("urn:problem-type:simpl:offboarding:payloadTooLarge");
        assertThat(ProblemType.UNSUPPORTED_MEDIA_TYPE.urn())
                .isEqualTo("urn:problem-type:simpl:offboarding:unsupportedMediaType");
        assertThat(ProblemType.INTERNAL_ERROR.urn()).isEqualTo("urn:problem-type:simpl:offboarding:internalError");
        assertThat(ProblemType.DEPENDENCY_UNAVAILABLE.urn())
                .isEqualTo("urn:problem-type:simpl:offboarding:dependencyUnavailable");
    }

    @Test
    void thereAreExactlyThirteenProblemTypes() {
        assertThat(ProblemType.values()).hasSize(13);
    }

    @Test
    void httpStatusesAreAsSpecified() {
        assertThat(ProblemType.INVALID_INPUT.status()).isEqualTo(400);
        assertThat(ProblemType.AUTHENTICATION_REQUIRED.status()).isEqualTo(401);
        assertThat(ProblemType.ACCESS_DENIED.status()).isEqualTo(403);
        assertThat(ProblemType.RESOURCE_NOT_FOUND.status()).isEqualTo(404);
        assertThat(ProblemType.METHOD_NOT_ALLOWED.status()).isEqualTo(405);
        assertThat(ProblemType.INVALID_STATE.status()).isEqualTo(409);
        assertThat(ProblemType.RESOURCE_IN_USE.status()).isEqualTo(409);
        assertThat(ProblemType.SAME_OPERATOR.status()).isEqualTo(409);
        assertThat(ProblemType.PAYLOAD_TOO_LARGE.status()).isEqualTo(413);
        assertThat(ProblemType.UNSUPPORTED_MEDIA_TYPE.status()).isEqualTo(415);
        assertThat(ProblemType.INTERNAL_ERROR.status()).isEqualTo(500);
        assertThat(ProblemType.DEPENDENCY_UNAVAILABLE.status()).isEqualTo(503);
    }
}
