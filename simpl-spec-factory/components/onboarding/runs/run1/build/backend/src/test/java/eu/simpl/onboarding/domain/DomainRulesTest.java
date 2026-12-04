package eu.simpl.onboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.domain.EvaluationOutcome.ExecutionResult;
import eu.simpl.onboarding.domain.RequestStateMachine.Action;
import eu.simpl.onboarding.domain.RequestStateMachine.Transition;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests of the domain rules: state machine (D7, D10), evaluation (D8), limits and value checks. */
class DomainRulesTest {

    @Nested
    class StateMachine {

        @ParameterizedTest
        @CsvSource({
            "IN_PROGRESS,SUBMIT_TO_EVALUATION,EVALUATING",
            "IN_PROGRESS,SUBMIT_TO_REVIEW,IN_REVIEW",
            "EVALUATING,EVALUATION_RETURNED_FOR_CORRECTION,IN_PROGRESS",
            "EVALUATING,EVALUATION_TO_REVIEW,IN_REVIEW",
            "EVALUATING,EVALUATION_APPROVED,APPROVED",
            "EVALUATING,STUCK_EVALUATION_TO_REVIEW,IN_REVIEW",
            "IN_REVIEW,REQUEST_REVISION,IN_PROGRESS",
            "IN_REVIEW,APPROVE,APPROVED",
            "IN_REVIEW,REJECT,REJECTED",
            "IN_REVIEW,RETRY_FAULT_RULES,EVALUATING",
            "IN_PROGRESS,EXPIRE,REJECTED"
        })
        void allowedTransitions(OnboardingStatus from, Transition transition, OnboardingStatus to) {
            assertThat(RequestStateMachine.target(from, transition)).contains(to);
        }

        @ParameterizedTest
        @EnumSource(Transition.class)
        void finalStatesAllowNoTransition(Transition transition) {
            assertThat(RequestStateMachine.target(OnboardingStatus.APPROVED, transition))
                    .isEmpty();
            assertThat(RequestStateMachine.target(OnboardingStatus.REJECTED, transition))
                    .isEmpty();
        }

        @Test
        void eachTransitionHasExactlyOneSource() {
            for (Transition t : Transition.values()) {
                long sources = Arrays.stream(OnboardingStatus.values())
                        .map(s -> RequestStateMachine.target(s, t))
                        .filter(Optional::isPresent)
                        .count();
                assertThat(sources).as(t.name()).isEqualTo(1);
            }
        }

        @Test
        void notaryCannotApproveOrRejectOutsideReview() {
            for (OnboardingStatus s : EnumSet.of(OnboardingStatus.IN_PROGRESS, OnboardingStatus.EVALUATING)) {
                assertThat(RequestStateMachine.target(s, Transition.APPROVE)).isEmpty();
                assertThat(RequestStateMachine.target(s, Transition.REJECT)).isEmpty();
            }
        }

        @ParameterizedTest
        @CsvSource({
            "APPLICANT_COMMENT,IN_PROGRESS",
            "NOTARY_COMMENT,IN_REVIEW",
            "APPLICANT_DOCUMENT_CHANGE,IN_PROGRESS",
            "NOTARY_REQUEST_DOCUMENT,IN_REVIEW",
            "NOTARY_SET_IDENTITY_ATTRIBUTES,IN_REVIEW",
            "SET_CREDENTIAL_ID,APPROVED",
            "RETENTION_DELETE,REJECTED"
        })
        void singleStatusActions(Action action, OnboardingStatus only) {
            for (OnboardingStatus s : OnboardingStatus.values()) {
                assertThat(RequestStateMachine.allows(s, action))
                        .as(action + " in " + s)
                        .isEqualTo(s == only);
            }
        }

        @Test
        void deletionAndExpirationWindows() {
            for (OnboardingStatus s : OnboardingStatus.values()) {
                assertThat(RequestStateMachine.allows(s, Action.APPLICANT_DELETE))
                        .isEqualTo(!s.isFinal());
                assertThat(RequestStateMachine.allows(s, Action.NOTARY_DELETE)).isEqualTo(s.isFinal());
                assertThat(RequestStateMachine.allows(s, Action.NOTARY_SET_EXPIRATION))
                        .isEqualTo(!s.isFinal());
            }
        }

        @Test
        void labelsAreFixed() {
            assertThat(Arrays.stream(OnboardingStatus.values()).map(OnboardingStatus::label))
                    .containsExactly("In progress", "Evaluating", "In review", "Approved", "Rejected");
            assertThat(OnboardingStatus.APPROVED.id()).isNotEqualTo(OnboardingStatus.REJECTED.id());
        }
    }

    @Nested
    class Evaluation {

        private ExecutionResult r(RuleExecutionStatus s, boolean required, boolean forApproval) {
            return new ExecutionResult(s, required, forApproval);
        }

        @Test
        void requiredRejectedWinsOverEverything() {
            assertThat(EvaluationOutcome.decide(
                            List.of(
                                    r(RuleExecutionStatus.REJECTED, true, false),
                                    r(RuleExecutionStatus.FAULT, false, false),
                                    r(RuleExecutionStatus.SUCCESS, false, true)),
                            true))
                    .isEqualTo(EvaluationOutcome.RETURN_FOR_CORRECTION);
        }

        @Test
        void faultGoesToReview() {
            assertThat(EvaluationOutcome.decide(
                            List.of(
                                    r(RuleExecutionStatus.FAULT, true, true),
                                    r(RuleExecutionStatus.SUCCESS, true, true)),
                            true))
                    .isEqualTo(EvaluationOutcome.REVIEW);
        }

        @Test
        void allSuccessWithApprovalRuleAndAttributesApproves() {
            assertThat(EvaluationOutcome.decide(
                            List.of(
                                    r(RuleExecutionStatus.SUCCESS, true, true),
                                    r(RuleExecutionStatus.SUCCESS, false, false)),
                            true))
                    .isEqualTo(EvaluationOutcome.AUTO_APPROVE);
        }

        @Test
        void noIdentityAttributeMeansReview() {
            assertThat(EvaluationOutcome.decide(List.of(r(RuleExecutionStatus.SUCCESS, true, true)), false))
                    .isEqualTo(EvaluationOutcome.REVIEW);
        }

        @Test
        void noApprovalRuleMeansReview() {
            assertThat(EvaluationOutcome.decide(List.of(r(RuleExecutionStatus.SUCCESS, true, false)), true))
                    .isEqualTo(EvaluationOutcome.REVIEW);
        }

        @Test
        void optionalRejectedMeansReviewNeverApproval() {
            assertThat(EvaluationOutcome.decide(
                            List.of(
                                    r(RuleExecutionStatus.SUCCESS, true, true),
                                    r(RuleExecutionStatus.REJECTED, false, false)),
                            true))
                    .isEqualTo(EvaluationOutcome.REVIEW);
        }

        @Test
        void compositeAll() {
            assertThat(CompositeStrategy.ALL.combine(List.of(RuleExecutionStatus.REJECTED, RuleExecutionStatus.FAULT)))
                    .isEqualTo(RuleExecutionStatus.FAULT);
            assertThat(CompositeStrategy.ALL.combine(
                            List.of(RuleExecutionStatus.SUCCESS, RuleExecutionStatus.REJECTED)))
                    .isEqualTo(RuleExecutionStatus.REJECTED);
            assertThat(CompositeStrategy.ALL.combine(List.of(RuleExecutionStatus.SUCCESS, RuleExecutionStatus.SUCCESS)))
                    .isEqualTo(RuleExecutionStatus.SUCCESS);
        }

        @Test
        void compositeAtLeastOne() {
            assertThat(CompositeStrategy.AT_LEAST_ONE.combine(
                            List.of(RuleExecutionStatus.FAULT, RuleExecutionStatus.SUCCESS)))
                    .isEqualTo(RuleExecutionStatus.SUCCESS);
            assertThat(CompositeStrategy.AT_LEAST_ONE.combine(
                            List.of(RuleExecutionStatus.FAULT, RuleExecutionStatus.REJECTED)))
                    .isEqualTo(RuleExecutionStatus.FAULT);
            assertThat(CompositeStrategy.AT_LEAST_ONE.combine(
                            List.of(RuleExecutionStatus.REJECTED, RuleExecutionStatus.REJECTED)))
                    .isEqualTo(RuleExecutionStatus.REJECTED);
        }

        @Test
        void ruleTreeDepthChildrenAndDocuments() {
            UUID d1 = UUID.randomUUID();
            UUID d2 = UUID.randomUUID();
            RuleDefinition leaf1 = leaf(d1);
            RuleDefinition leaf2 = leaf(d2);
            RuleDefinition inner = composite(List.of(leaf1, leaf2));
            RuleDefinition outer = composite(List.of(inner, leaf1));
            assertThat(leaf1.depth()).isEqualTo(1);
            assertThat(inner.depth()).isEqualTo(1);
            assertThat(outer.depth()).isEqualTo(2);
            assertThat(outer.documentTemplateIds()).containsExactly(d1, d2);
            assertThat(outer.childCountsValid()).isTrue();
            assertThat(composite(List.of(leaf1)).childCountsValid()).isFalse();
            assertThat(composite(java.util.Collections.nCopies(11, leaf1)).childCountsValid())
                    .isFalse();
            assertThat(composite(null).children()).isEmpty();
        }

        private RuleDefinition leaf(UUID doc) {
            return new RuleDefinition(
                    UUID.randomUUID(),
                    RuleType.DOCUMENT_PRESENCE_CHECK,
                    "p",
                    "d",
                    Instant.EPOCH,
                    null,
                    true,
                    false,
                    true,
                    doc,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null);
        }

        private RuleDefinition composite(List<RuleDefinition> children) {
            return new RuleDefinition(
                    UUID.randomUUID(),
                    RuleType.COMPOSITE,
                    "c",
                    "d",
                    Instant.EPOCH,
                    null,
                    true,
                    false,
                    true,
                    null,
                    null,
                    CompositeStrategy.ALL,
                    children,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null);
        }
    }

    @Nested
    class Values {

        @Test
        void credentialIdMustDecodeTo48Bytes() {
            byte[] digest = new byte[48];
            digest[0] = 0;
            digest[1] = 7;
            for (int i = 2; i < 48; i++) {
                digest[i] = (byte) i;
            }
            String valid = CredentialIdPolicy.encode(digest);
            assertThat(CredentialIdPolicy.isValid(valid)).isTrue();
            assertThat(CredentialIdPolicy.decode(valid)).isEqualTo(digest);
            assertThat(CredentialIdPolicy.isValid(CredentialIdPolicy.encode(new byte[32])))
                    .isFalse();
            assertThat(CredentialIdPolicy.isValid("0OIl")).isFalse();
            assertThat(CredentialIdPolicy.isValid("z" + valid)).isFalse();
            assertThat(CredentialIdPolicy.isValid(null)).isFalse();
            assertThat(CredentialIdPolicy.isValid("")).isFalse();
            assertThat(CredentialIdPolicy.isValid("1".repeat(256))).isFalse();
            assertThat(CredentialIdPolicy.decode("1")).hasSize(1);
        }

        @Test
        void expiryUsesHourLengthAndOnlyInProgress() {
            Duration hour = Duration.ofSeconds(1);
            Instant t0 = Instant.parse("2026-01-01T00:00:00Z");
            assertThat(ExpiryPolicy.length(2, ExpirationTimeUnit.DAY, hour)).isEqualTo(Duration.ofSeconds(48));
            assertThat(ExpiryPolicy.length(1, ExpirationTimeUnit.YEAR, Duration.ofHours(1)))
                    .isEqualTo(Duration.ofDays(365));
            assertThat(ExpiryPolicy.isExpired(
                            OnboardingStatus.IN_PROGRESS, t0, 3, ExpirationTimeUnit.HOUR, hour, t0.plusSeconds(3)))
                    .isTrue();
            assertThat(ExpiryPolicy.isExpired(
                            OnboardingStatus.IN_PROGRESS, t0, 3, ExpirationTimeUnit.HOUR, hour, t0.plusSeconds(2)))
                    .isFalse();
            assertThat(ExpiryPolicy.isExpired(
                            OnboardingStatus.IN_REVIEW, t0, 1, ExpirationTimeUnit.HOUR, hour, t0.plusSeconds(99)))
                    .isFalse();
            assertThat(ExpiryPolicy.isValidTimeframe(0)).isFalse();
            assertThat(ExpiryPolicy.isValidTimeframe(1)).isTrue();
            assertThat(ExpiryPolicy.isValidTimeframe(1000)).isTrue();
            assertThat(ExpiryPolicy.isValidTimeframe(1001)).isFalse();
            assertThat(ExpiryPolicy.EXPIRY_CAUSE).isEqualTo("Closed due to inactivity");
        }

        @Test
        void contentSignatures() {
            assertThat(ContentSignature.matches("application/pdf", "%PDF-1.7".getBytes()))
                    .isTrue();
            assertThat(ContentSignature.matches("application/pdf", "hello".getBytes()))
                    .isFalse();
            assertThat(ContentSignature.matches("application/pdf", "%P".getBytes()))
                    .isFalse();
            assertThat(ContentSignature.matches(
                            "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1}))
                    .isTrue();
            assertThat(ContentSignature.matches(" IMAGE/JPEG ", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}))
                    .isTrue();
            assertThat(ContentSignature.matches("image/jpeg", new byte[] {1, 2, 3}))
                    .isFalse();
            assertThat(ContentSignature.matches("application/json", new byte[] {1}))
                    .isTrue();
            assertThat(ContentSignature.matches(null, new byte[] {1})).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"plain", "line\nbreak", "tab\there", "<b>markup stays text</b>", ""})
        void plainTextAccepted(String text) {
            assertThat(PlainText.isPlainText(text)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"bell\u0007", "nul\u0000", "cr\r", "esc\u001b[0m", "del\u007f"})
        void controlCharactersRefused(String text) {
            assertThat(PlainText.isPlainText(text)).isFalse();
        }

        @Test
        void hasText() {
            assertThat(PlainText.isPlainText(null)).isTrue();
            assertThat(PlainText.hasText(null)).isFalse();
            assertThat(PlainText.hasText("  ")).isFalse();
            assertThat(PlainText.hasText(" a ")).isTrue();
        }

        @ParameterizedTest
        @CsvSource({
            "https://localhost/validation/ok,true",
            "https://LOCALHOST:8443/x,true",
            "http://localhost/x,false",
            "https://user:pw@localhost/x,false",
            "https://evil.example/x,false",
            "/relative,false",
            "'https://local host/x',false",
            "ftp://localhost/x,false"
        })
        void validationUriPolicy(String uri, boolean allowed) {
            assertThat(ValidationUriPolicy.isAllowed(uri, Set.of("localhost"))).isEqualTo(allowed);
        }

        @Test
        void emptyAllowListRefusesEverything() {
            assertThat(ValidationUriPolicy.isAllowed("https://localhost/x", Set.of()))
                    .isFalse();
            assertThat(ValidationUriPolicy.isAllowed(null, Set.of("localhost"))).isFalse();
            assertThat(ValidationUriPolicy.isAllowed(" ", Set.of("localhost"))).isFalse();
        }

        @Test
        void participantTypesAreFixed() {
            assertThat(ParticipantType.fromValue("CONSUMER")).contains(ParticipantType.CONSUMER);
            assertThat(ParticipantType.fromValue("consumer")).isEmpty();
            assertThat(ParticipantType.fromId(ParticipantType.DATA_PROVIDER.id()))
                    .contains(ParticipantType.DATA_PROVIDER);
            assertThat(ParticipantType.fromId(UUID.randomUUID())).isEmpty();
            assertThat(Arrays.stream(ParticipantType.values()).map(ParticipantType::label))
                    .containsExactly("Consumer", "Data Provider", "Infrastructure Provider", "Application Provider");
        }

        @Test
        void eidasConditions() {
            assertThat(EidasAttributeCondition.IS_PRESENT.test(List.of("", "x"), null))
                    .isTrue();
            assertThat(EidasAttributeCondition.IS_PRESENT.test(List.of(""), null))
                    .isFalse();
            assertThat(EidasAttributeCondition.IS_PRESENT.test(List.of(), null)).isFalse();
            assertThat(EidasAttributeCondition.CONTAINS.test(List.of("Tester"), "est"))
                    .isTrue();
            assertThat(EidasAttributeCondition.CONTAINS.test(List.of("Tester"), "TEST"))
                    .isFalse();
            assertThat(EidasAttributeCondition.CONTAINS.test(List.of("a", "Tester"), "Test"))
                    .isTrue();
            assertThat(EidasAttributeCondition.CONTAINS.test(List.of("Tester"), null))
                    .isFalse();
        }

        @Test
        void authProviderClaim() {
            assertThat(AuthProvider.fromClaim("EIDAS")).isEqualTo(AuthProvider.EIDAS);
            assertThat(AuthProvider.fromClaim(" eidas ")).isEqualTo(AuthProvider.EIDAS);
            assertThat(AuthProvider.fromClaim(null)).isEqualTo(AuthProvider.SIMPL_AUTH);
            assertThat(AuthProvider.fromClaim("other")).isEqualTo(AuthProvider.SIMPL_AUTH);
            assertThat(AuthProvider.fromClaim(42)).isEqualTo(AuthProvider.SIMPL_AUTH);
        }

        @Test
        void timeUnits() {
            assertThat(ExpirationTimeUnit.HOUR.hours()).isEqualTo(1);
            assertThat(ExpirationTimeUnit.DAY.hours()).isEqualTo(24);
            assertThat(ExpirationTimeUnit.YEAR.hours()).isEqualTo(8760);
        }
    }
}
