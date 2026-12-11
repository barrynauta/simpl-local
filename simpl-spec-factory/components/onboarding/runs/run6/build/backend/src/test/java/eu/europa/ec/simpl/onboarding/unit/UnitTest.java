package eu.europa.ec.simpl.onboarding.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestRuleEntity;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
import eu.europa.ec.simpl.onboarding.error.ApiException;
import eu.europa.ec.simpl.onboarding.security.Caller;
import eu.europa.ec.simpl.onboarding.security.TokenDecoder;
import eu.europa.ec.simpl.onboarding.service.EvaluationService;
import eu.europa.ec.simpl.onboarding.service.RuleEvaluator;
import eu.europa.ec.simpl.onboarding.support.Tokens;
import eu.europa.ec.simpl.onboarding.util.Base58;
import eu.europa.ec.simpl.onboarding.util.Check;
import eu.europa.ec.simpl.onboarding.util.MimeCheck;
import eu.europa.ec.simpl.onboarding.util.Paging;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class UnitTest {

    @Test
    void base58RoundTripAndCredentialIds() {
        byte[] bytes = new byte[48];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) (i * 7);
        }
        bytes[0] = 0;
        String s = Base58.encode(bytes);
        assertThat(Base58.decode(s)).isEqualTo(bytes);
        assertThat(Base58.isCredentialId(s)).isTrue();
        assertThat(Base58.isCredentialId("9SfFoZ9o2a2sYr4JH3egfBvq2GEEYM5cAEAP7eiZCc8GqLTyon6Rb6WhwAFUcLRPwm"))
                .isTrue();
        assertThat(Base58.isCredentialId("abc")).isFalse();
        assertThat(Base58.isCredentialId("0OIl")).isFalse();
        assertThat(Base58.isCredentialId(null)).isFalse();
        assertThat(Base58.isCredentialId("")).isFalse();
    }

    @Test
    void tokenDecoding() {
        Caller c = TokenDecoder.decode(Tokens.notary());
        assertThat(c.isNotary()).isTrue();
        assertThat(c.isApplicant()).isFalse();
        Caller e = TokenDecoder.decode(Tokens.eidasApplicant("eid-unit"));
        assertThat(e.isApplicant()).isTrue();
        assertThat(e.isEidasLogin()).isTrue();
        assertThat(e.authProvider()).isEqualTo("EIDAS");
        Caller m = TokenDecoder.decode(Tokens.manager());
        assertThat(m.isManager()).isTrue();
        assertThat(m.actorName()).isNotBlank();
        Caller realm = TokenDecoder.decode(Tokens.token("s", "u", "authority", null));
        assertThat(realm.roles()).isEmpty();
        assertThatThrownBy(() -> TokenDecoder.decode("not-a-token")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void compositeRanking() {
        var S = ExecutionStatus.SUCCESS;
        var R = ExecutionStatus.REJECTED;
        var F = ExecutionStatus.FAULT;
        assertThat(RuleEvaluator.combine(CompositeStrategy.ALL, List.of(S, F, R)))
                .isEqualTo(R);
        assertThat(RuleEvaluator.combine(CompositeStrategy.ALL, List.of(S, F))).isEqualTo(F);
        assertThat(RuleEvaluator.combine(CompositeStrategy.ALL, List.of(S, S))).isEqualTo(S);
        assertThat(RuleEvaluator.combine(CompositeStrategy.ALL, List.of())).isEqualTo(S);
        assertThat(RuleEvaluator.combine(CompositeStrategy.AT_LEAST_ONE, List.of(F, R, S)))
                .isEqualTo(S);
        assertThat(RuleEvaluator.combine(CompositeStrategy.AT_LEAST_ONE, List.of(F, R)))
                .isEqualTo(R);
        assertThat(RuleEvaluator.combine(CompositeStrategy.AT_LEAST_ONE, List.of(F)))
                .isEqualTo(F);
    }

    private static RequestRuleEntity rule(ExecutionStatus s, boolean required, boolean forApproval) {
        RequestRuleEntity r = new RequestRuleEntity();
        r.status = s;
        r.required = required;
        r.forApproval = forApproval;
        return r;
    }

    @Test
    void evaluationOutcomeTable() {
        var S = ExecutionStatus.SUCCESS;
        assertThat(EvaluationService.outcome(List.of(
                        rule(ExecutionStatus.REJECTED, true, false), rule(ExecutionStatus.FAULT, false, false))))
                .isEqualTo(RequestStatus.IN_PROGRESS);
        assertThat(EvaluationService.outcome(List.of(rule(ExecutionStatus.REJECTED, false, false))))
                .isEqualTo(RequestStatus.IN_REVIEW);
        assertThat(EvaluationService.outcome(List.of(rule(ExecutionStatus.FAULT, false, true), rule(S, false, true))))
                .isEqualTo(RequestStatus.IN_REVIEW);
        assertThat(EvaluationService.outcome(List.of(rule(S, true, true), rule(S, false, false))))
                .isEqualTo(RequestStatus.APPROVED);
        assertThat(EvaluationService.outcome(List.of(rule(S, true, false)))).isEqualTo(RequestStatus.IN_REVIEW);
        assertThat(EvaluationService.outcome(List.of())).isEqualTo(RequestStatus.IN_REVIEW);
    }

    @Test
    void checks() {
        assertThat(Check.text(" a ", "f", 10)).isNotNull();
        assertThatThrownBy(() -> Check.text(null, "f", 10)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Check.text("", "f", 10)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Check.text("x".repeat(11), "f", 10)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Check.optionalText("a\u0000b", "f", 10)).isInstanceOf(ApiException.class);
        assertThat(Check.optionalText(null, "f", 10)).isNull();
        assertThat(Check.email("a@b.org", "e")).isEqualTo("a@b.org");
        assertThatThrownBy(() -> Check.email("nope", "e")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Check.present(null, "p")).isInstanceOf(ApiException.class);
        assertThat(Check.timeframe(0L, "t")).isZero();
        assertThat(Check.timeframe(1000L, "t")).isEqualTo(1000);
        assertThatThrownBy(() -> Check.timeframe(-1L, "t")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Check.timeframe(1001L, "t")).isInstanceOf(ApiException.class);
        assertThat(Check.hasNul("ok")).isFalse();
    }

    @Test
    void paging() {
        Map<String, String> props = Map.of("createdAt", "createdAt", "organization", "organization");
        Sort def = Sort.by("createdAt");
        var p = Paging.of(null, null, null, props, def, 100);
        assertThat(p.getPageNumber()).isZero();
        assertThat(p.getPageSize()).isEqualTo(10);
        assertThat(Paging.of(1, 500, null, props, def, 100).getPageSize()).isEqualTo(100);
        var sorted = Paging.of(0, 5, new String[] {"organization,desc", "createdAt"}, props, def, 100);
        assertThat(sorted.getSort().getOrderFor("organization").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThatThrownBy(() -> Paging.of(-1, 5, null, props, def, 100)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of(0, 0, null, props, def, 100)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of(0, 5, new String[] {"nope"}, props, def, 100))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of(0, 5, new String[] {"createdAt,sideways"}, props, def, 100))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Paging.of(Integer.MAX_VALUE, 100, null, props, def, 100))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void mimeChecks() {
        MimeCheck m = new MimeCheck();
        assertThat(m.isSupported("application/pdf")).isTrue();
        assertThat(m.isSupported("application/x-not-a-type")).isFalse();
        assertThat(m.supported("pdf")).contains("application/pdf");
        byte[] pdf = "%PDF-1.4\n%%EOF\n".getBytes();
        assertThat(m.matches(pdf, "a.pdf", "application/pdf")).isTrue();
        assertThat(m.matches("hello".getBytes(), "a.pdf", "application/pdf")).isFalse();
        assertThat(m.matches(pdf, "a.png", "image/png")).isFalse();
    }

    @Test
    void timeUnits() {
        Duration hour = Duration.ofHours(1);
        assertThat(TimeUnit.HOUR.length(2, hour)).isEqualTo(Duration.ofHours(2));
        assertThat(TimeUnit.DAY.length(1, hour)).isEqualTo(Duration.ofHours(24));
        assertThat(TimeUnit.YEAR.length(1, hour).toHours()).isEqualTo(8765);
    }
}
