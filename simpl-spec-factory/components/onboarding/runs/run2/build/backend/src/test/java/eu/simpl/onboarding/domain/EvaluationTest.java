package eu.simpl.onboarding.domain;

import static eu.simpl.onboarding.domain.Enums.ExecutionStatus.FAULT;
import static eu.simpl.onboarding.domain.Enums.ExecutionStatus.NOT_EXECUTED;
import static eu.simpl.onboarding.domain.Enums.ExecutionStatus.REJECTED;
import static eu.simpl.onboarding.domain.Enums.ExecutionStatus.SUCCESS;
import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.domain.Enums.Strategy;
import eu.simpl.onboarding.domain.Evaluation.Outcome;
import eu.simpl.onboarding.domain.Evaluation.Result;
import java.util.List;
import org.junit.jupiter.api.Test;

/** D8: outcome precedence and composite strategies. */
class EvaluationTest {

    @Test
    void requiredRejectionWinsOverFault() {
        assertThat(Evaluation.outcome(List.of(new Result(REJECTED, true, false), new Result(FAULT, true, true)), true))
                .isEqualTo(Outcome.RETURN_FOR_CORRECTION);
    }

    @Test
    void optionalRejectionGoesToReview() {
        assertThat(Evaluation.outcome(List.of(new Result(REJECTED, false, false), new Result(SUCCESS, true, true)), true))
                .isEqualTo(Outcome.IN_REVIEW);
    }

    @Test
    void faultGoesToReview() {
        assertThat(Evaluation.outcome(List.of(new Result(FAULT, true, true)), true)).isEqualTo(Outcome.IN_REVIEW);
    }

    @Test
    void autoApprovalNeedsAllSuccessAForApprovalRuleAndAttributes() {
        List<Result> ok = List.of(new Result(SUCCESS, true, true), new Result(SUCCESS, false, false));
        assertThat(Evaluation.outcome(ok, true)).isEqualTo(Outcome.AUTO_APPROVE);
        assertThat(Evaluation.outcome(ok, false)).isEqualTo(Outcome.IN_REVIEW);
        assertThat(Evaluation.outcome(List.of(new Result(SUCCESS, true, false)), true)).isEqualTo(Outcome.IN_REVIEW);
        assertThat(Evaluation.outcome(List.of(), true)).isEqualTo(Outcome.IN_REVIEW);
    }

    @Test
    void compositeAll() {
        assertThat(Evaluation.composite(Strategy.ALL, List.of(SUCCESS, SUCCESS))).isEqualTo(SUCCESS);
        assertThat(Evaluation.composite(Strategy.ALL, List.of(SUCCESS, REJECTED))).isEqualTo(REJECTED);
        assertThat(Evaluation.composite(Strategy.ALL, List.of(REJECTED, FAULT))).isEqualTo(FAULT);
    }

    @Test
    void compositeAtLeastOne() {
        assertThat(Evaluation.composite(Strategy.AT_LEAST_ONE, List.of(REJECTED, SUCCESS))).isEqualTo(SUCCESS);
        assertThat(Evaluation.composite(Strategy.AT_LEAST_ONE, List.of(REJECTED, FAULT))).isEqualTo(FAULT);
        assertThat(Evaluation.composite(Strategy.AT_LEAST_ONE, List.of(REJECTED, REJECTED))).isEqualTo(REJECTED);
    }

    @Test
    void onlySuccessIsKeptOnSubmit() {
        assertThat(Evaluation.mustRunOnSubmit(SUCCESS)).isFalse();
        assertThat(Evaluation.mustRunOnSubmit(NOT_EXECUTED)).isTrue();
        assertThat(Evaluation.mustRunOnSubmit(FAULT)).isTrue();
        assertThat(Evaluation.mustRunOnSubmit(REJECTED)).isTrue();
    }
}
