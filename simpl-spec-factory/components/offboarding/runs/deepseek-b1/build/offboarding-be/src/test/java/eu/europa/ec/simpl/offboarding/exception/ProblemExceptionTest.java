package eu.europa.ec.simpl.offboarding.exception;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import org.junit.jupiter.api.Test;

class ProblemExceptionTest {

    @Test
    void keepsTypeAndDetail() {
        ProblemException e = new ProblemException(ProblemType.ACCESS_DENIED, "not allowed");
        assertThat(e.getType()).isEqualTo(ProblemType.ACCESS_DENIED);
        assertThat(e.getMessage()).isEqualTo("not allowed");
        assertThat(e.getCause()).isNull();
    }

    @Test
    void keepsTypeDetailAndCause() {
        RuntimeException cause = new RuntimeException("boom");
        ProblemException e = new ProblemException(ProblemType.INTERNAL_ERROR, "failed", cause);
        assertThat(e.getType()).isEqualTo(ProblemType.INTERNAL_ERROR);
        assertThat(e.getMessage()).isEqualTo("failed");
        assertThat(e.getCause()).isSameAs(cause);
    }
}
