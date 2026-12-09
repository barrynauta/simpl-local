package eu.simpl.onboarding.domain;

import static eu.simpl.onboarding.domain.ExecutionStatus.FAULT;
import static eu.simpl.onboarding.domain.ExecutionStatus.REJECTED;
import static eu.simpl.onboarding.domain.ExecutionStatus.SUCCESS;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class DomainRulesTest {

    @Test
    void compositeAllNeedsEverySuccess() {
        assertThat(RuleOutcomes.combine(CompositeStrategy.ALL, List.of(SUCCESS, SUCCESS)))
                .isEqualTo(SUCCESS);
        assertThat(RuleOutcomes.combine(CompositeStrategy.ALL, List.of(SUCCESS, REJECTED)))
                .isEqualTo(REJECTED);
        assertThat(RuleOutcomes.combine(CompositeStrategy.ALL, List.of(REJECTED, FAULT)))
                .isEqualTo(FAULT);
    }

    @Test
    void compositeAtLeastOneNeedsOneSuccess() {
        assertThat(RuleOutcomes.combine(CompositeStrategy.AT_LEAST_ONE, List.of(REJECTED, SUCCESS)))
                .isEqualTo(SUCCESS);
        assertThat(RuleOutcomes.combine(CompositeStrategy.AT_LEAST_ONE, List.of(REJECTED, FAULT)))
                .isEqualTo(FAULT);
        assertThat(RuleOutcomes.combine(CompositeStrategy.AT_LEAST_ONE, List.of(REJECTED, REJECTED)))
                .isEqualTo(REJECTED);
    }

    @Test
    void outcomePrecedence() {
        var reqRejected = new RuleOutcomes.Finished(REJECTED, true, false);
        var optRejected = new RuleOutcomes.Finished(REJECTED, false, false);
        var fault = new RuleOutcomes.Finished(FAULT, false, false);
        var approval = new RuleOutcomes.Finished(SUCCESS, false, true);
        var plain = new RuleOutcomes.Finished(SUCCESS, true, false);
        assertThat(RuleOutcomes.outcome(List.of(reqRejected, fault), true))
                .isEqualTo(RequestAction.RETURN_FOR_CORRECTION);
        assertThat(RuleOutcomes.outcome(List.of(fault, approval), true)).isEqualTo(RequestAction.EVALUATION_TO_REVIEW);
        assertThat(RuleOutcomes.outcome(List.of(approval, plain), true)).isEqualTo(RequestAction.AUTOMATIC_APPROVAL);
        assertThat(RuleOutcomes.outcome(List.of(approval, plain), false)).isEqualTo(RequestAction.EVALUATION_TO_REVIEW);
        assertThat(RuleOutcomes.outcome(List.of(plain), true)).isEqualTo(RequestAction.EVALUATION_TO_REVIEW);
        assertThat(RuleOutcomes.outcome(List.of(approval, optRejected), true))
                .isEqualTo(RequestAction.EVALUATION_TO_REVIEW);
        assertThat(RuleOutcomes.mustRunOnSubmit(SUCCESS)).isFalse();
        assertThat(RuleOutcomes.mustRunOnSubmit(FAULT)).isTrue();
        assertThat(RuleOutcomes.mustRunOnSubmit(ExecutionStatus.NOT_EXECUTED)).isTrue();
    }

    @Test
    void stateMachineAllowsOnlyTheTable() {
        assertThat(RequestStateMachine.next(RequestStatus.IN_PROGRESS, RequestAction.SUBMIT_TO_REVIEW))
                .contains(RequestStatus.IN_REVIEW);
        assertThat(RequestStateMachine.next(RequestStatus.IN_PROGRESS, RequestAction.SUBMIT_TO_EVALUATION))
                .contains(RequestStatus.EVALUATING);
        assertThat(RequestStateMachine.next(RequestStatus.IN_REVIEW, RequestAction.APPROVE))
                .contains(RequestStatus.APPROVED);
        assertThat(RequestStateMachine.next(RequestStatus.IN_REVIEW, RequestAction.REJECT))
                .contains(RequestStatus.REJECTED);
        assertThat(RequestStateMachine.next(RequestStatus.IN_PROGRESS, RequestAction.EXPIRE))
                .contains(RequestStatus.REJECTED);
        assertThat(RequestStateMachine.next(RequestStatus.EVALUATING, RequestAction.STUCK_EVALUATION))
                .contains(RequestStatus.IN_REVIEW);
        assertThat(RequestStateMachine.allows(RequestStatus.APPROVED, RequestAction.APPROVE))
                .isFalse();
        assertThat(RequestStateMachine.allows(RequestStatus.IN_PROGRESS, RequestAction.APPROVE))
                .isFalse();
        assertThat(RequestStateMachine.allows(RequestStatus.REJECTED, RequestAction.REQUEST_REVISION))
                .isFalse();
    }

    @ParameterizedTest
    @EnumSource(RequestStatus.class)
    void statusPolicyIsConsistent(RequestStatus s) {
        boolean open = s == RequestStatus.IN_PROGRESS || s == RequestStatus.EVALUATING || s == RequestStatus.IN_REVIEW;
        assertThat(StatusPolicy.applicantMayEditContent(s)).isEqualTo(s == RequestStatus.IN_PROGRESS);
        assertThat(StatusPolicy.notaryMayComment(s)).isEqualTo(s == RequestStatus.IN_REVIEW);
        assertThat(StatusPolicy.notaryMayRequestDocument(s)).isEqualTo(s == RequestStatus.IN_REVIEW);
        assertThat(StatusPolicy.notaryMayReplaceIdentityAttributes(s)).isEqualTo(s == RequestStatus.IN_REVIEW);
        assertThat(StatusPolicy.notaryMaySetTimeframe(s)).isEqualTo(open);
        assertThat(StatusPolicy.applicantMayDelete(s)).isEqualTo(open);
        assertThat(StatusPolicy.mayStoreCredentialId(s)).isEqualTo(s == RequestStatus.APPROVED);
        assertThat(StatusPolicy.notaryMayDelete(s)).isEqualTo(s.isFinal());
    }

    @Test
    void contentSignatures() {
        assertThat(ContentSignature.matches("application/pdf", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)))
                .isTrue();
        assertThat(ContentSignature.matches("APPLICATION/PDF", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII)))
                .isTrue();
        assertThat(ContentSignature.matches("application/pdf", "%PD".getBytes(StandardCharsets.US_ASCII)))
                .isFalse();
        assertThat(ContentSignature.matches("application/pdf", "hello".getBytes(StandardCharsets.US_ASCII)))
                .isFalse();
        assertThat(ContentSignature.matches(
                        "image/png", new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0}))
                .isTrue();
        assertThat(ContentSignature.matches("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1}))
                .isTrue();
        assertThat(ContentSignature.matches("image/jpeg", new byte[] {(byte) 0xFF, (byte) 0xD8, 0, 1}))
                .isFalse();
        assertThat(ContentSignature.matches("text/plain", new byte[] {1})).isTrue();
        assertThat(ContentSignature.matches(null, new byte[] {1})).isTrue();
    }

    @Test
    void base58RoundTripAndCredentialIds() {
        byte[] data = new byte[48];
        data[0] = 0;
        data[1] = 0;
        for (int i = 2; i < data.length; i++) {
            data[i] = (byte) (i * 7);
        }
        String encoded = Base58.encode(data);
        assertThat(encoded).startsWith("11");
        assertThat(Base58.decode(encoded)).hasValueSatisfying(d -> assertThat(d).isEqualTo(data));
        assertThat(Base58.isCredentialId(encoded)).isTrue();
        assertThat(Base58.isCredentialId(Base58.encode(new byte[] {5, 6, 7}))).isFalse();
        assertThat(Base58.isCredentialId("0OIl")).isFalse();
        assertThat(Base58.isCredentialId("")).isFalse();
        assertThat(Base58.isCredentialId(null)).isFalse();
        assertThat(Base58.decode("abc0")).isEmpty();
    }

    @Test
    void plainText() {
        assertThat(PlainText.isPlainText("line one\nline\ttwo")).isTrue();
        assertThat(PlainText.isPlainText("bell\u0007")).isFalse();
        assertThat(PlainText.isPlainText("del\u007F")).isFalse();
        assertThat(PlainText.isPlainText("cr\r")).isFalse();
        assertThat(PlainText.isBlank(null)).isTrue();
        assertThat(PlainText.isBlank("  ")).isTrue();
        assertThat(PlainText.isBlank(" a ")).isFalse();
    }

    @Test
    void expirationUnitsAndParticipantTypes() {
        assertThat(ExpirationTimeUnit.DAY.hours()).isEqualTo(24);
        assertThat(ExpirationTimeUnit.YEAR.hours()).isEqualTo(8760);
        assertThat(ExpirationTimeUnit.DAY.lengthOf(2, Duration.ofSeconds(1))).isEqualTo(Duration.ofSeconds(48));
        assertThat(ExpirationTimeUnit.HOUR.lengthOf(3, Duration.ofHours(1))).isEqualTo(Duration.ofHours(3));
        assertThat(ParticipantType.byId(ParticipantType.CONSUMER.id())).contains(ParticipantType.CONSUMER);
        assertThat(ParticipantType.byId(UUID.randomUUID())).isEmpty();
        assertThat(ParticipantType.DATA_PROVIDER.label()).isEqualTo("Data Provider");
    }
}
