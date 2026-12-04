package eu.simpl.onboarding.domain;

import static eu.simpl.onboarding.domain.Enums.RequestStatus.APPROVED;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.EVALUATING;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.IN_PROGRESS;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.IN_REVIEW;
import static eu.simpl.onboarding.domain.Enums.RequestStatus.REJECTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.domain.Enums.RequestStatus;
import eu.simpl.onboarding.domain.StateMachine.Action;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** D7 and D10: which action is allowed from which status, and where it leads. */
class StateMachineTest {

    @Test
    void notaryDecisionsOnlyInReview() {
        for (Action a : Set.of(Action.APPROVE, Action.REJECT, Action.REQUEST_REVISION, Action.EVALUATE_FAULT_RULES,
                Action.NOTARY_COMMENT, Action.REQUEST_ADDITIONAL_DOCUMENT, Action.REPLACE_IDENTITY_ATTRIBUTES)) {
            for (RequestStatus s : RequestStatus.values()) {
                assertThat(StateMachine.allowed(a, s)).as(a + " from " + s).isEqualTo(s == IN_REVIEW);
            }
        }
    }

    @Test
    void applicantChangesOnlyInProgress() {
        for (Action a : Set.of(Action.SUBMIT, Action.UPLOAD_DOCUMENT, Action.DELETE_DOCUMENT, Action.FETCH_EIDAS,
                Action.APPLICANT_COMMENT, Action.EXPIRE)) {
            for (RequestStatus s : RequestStatus.values()) {
                assertThat(StateMachine.allowed(a, s)).as(a + " from " + s).isEqualTo(s == IN_PROGRESS);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(RequestStatus.class)
    void deleteSplitsBetweenApplicantAndNotary(RequestStatus s) {
        boolean open = EnumSet.of(IN_PROGRESS, EVALUATING, IN_REVIEW).contains(s);
        assertThat(StateMachine.allowed(Action.APPLICANT_DELETE, s)).isEqualTo(open);
        assertThat(StateMachine.allowed(Action.NOTARY_DELETE, s)).isEqualTo(!open);
    }

    @Test
    void targets() {
        assertThat(StateMachine.target(Action.REQUEST_REVISION)).isEqualTo(IN_PROGRESS);
        assertThat(StateMachine.target(Action.APPROVE)).isEqualTo(APPROVED);
        assertThat(StateMachine.target(Action.AUTO_APPROVE)).isEqualTo(APPROVED);
        assertThat(StateMachine.target(Action.REJECT)).isEqualTo(REJECTED);
        assertThat(StateMachine.target(Action.EXPIRE)).isEqualTo(REJECTED);
        assertThat(StateMachine.target(Action.EVALUATE_FAULT_RULES)).isEqualTo(EVALUATING);
        assertThat(StateMachine.target(Action.STUCK_JOB)).isEqualTo(IN_REVIEW);
        assertThatThrownBy(() -> StateMachine.target(Action.SUBMIT)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void submitTarget() {
        assertThat(StateMachine.submitTarget(true)).isEqualTo(EVALUATING);
        assertThat(StateMachine.submitTarget(false)).isEqualTo(IN_REVIEW);
    }

    @Test
    void credentialOnlyAfterApproval() {
        assertThat(StateMachine.allowed(Action.SET_CREDENTIAL, APPROVED)).isTrue();
        assertThat(StateMachine.allowed(Action.SET_CREDENTIAL, IN_REVIEW)).isFalse();
        assertThat(StateMachine.allowed(Action.SET_EXPIRATION, APPROVED)).isFalse();
    }
}
