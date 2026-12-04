package eu.simpl.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.domain.Enums.Condition;
import eu.simpl.onboarding.domain.Enums.RuleType;
import eu.simpl.onboarding.domain.Enums.Strategy;
import eu.simpl.onboarding.service.RuleService.RuleInput;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** D8, D24: the validation rule body, per type, with nesting limits. */
class RuleParseTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String DT = "\"documentTemplate\":{\"id\":\"11111111-1111-1111-1111-111111111111\",\"name\":\"ignored\"}";
    private static final String BASE = "\"name\":\"r\",\"description\":\"d\",\"validSince\":\"2026-01-01T00:00:00Z\"";
    private static final String FLAGS = ",\"active\":true,\"forApproval\":false,\"required\":true";

    private static RuleInput parse(String json) {
        return RuleService.parse(Body.object(JSON.readTree(json)), 1, true);
    }

    private static void invalid(String json, String detail) {
        assertThatThrownBy(() -> parse(json)).isInstanceOf(ApiException.class).hasMessageContaining(detail);
    }

    private static String presence() {
        return "{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + "," + DT + "}";
    }

    @Test
    void presenceRule() {
        RuleInput r = parse("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + FLAGS + "," + DT + "}");
        assertThat(r.type()).isEqualTo(RuleType.DOCUMENT_PRESENCE_CHECK);
        assertThat(r.documentTemplateId()).isNotNull();
        assertThat(r.usesEidas()).isFalse();
    }

    @Test
    void topLevelFlagsAreRequired() {
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + "," + DT + "}", "is required");
    }

    @Test
    void contentRuleNeedsAnEndpoint() {
        invalid("{\"ruleType\":\"DOCUMENT_CONTENT_CHECK\"," + BASE + FLAGS + "," + DT + "}", "validationUri");
        RuleInput r = parse("{\"ruleType\":\"DOCUMENT_CONTENT_CHECK\"," + BASE + FLAGS + "," + DT
                + ",\"validationUri\":\"https://v.example/x\"}");
        assertThat(r.validationUri()).isEqualTo("https://v.example/x");
    }

    @Test
    void fieldsOfOtherTypesAreRefused() {
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + FLAGS + "," + DT
                + ",\"validationUri\":\"https://v.example/x\"}", "not accepted for this rule type");
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + FLAGS + "," + DT + ",\"strategy\":\"ALL\"}",
                "not accepted for this rule type");
    }

    @Test
    void validityInterval() {
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + FLAGS + "," + DT
                + ",\"validTo\":\"2025-01-01T00:00:00Z\"}", "must be after validSince");
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\",\"name\":\"  \",\"description\":\"d\","
                + "\"validSince\":\"2026-01-01T00:00:00Z\"" + FLAGS + "," + DT + "}", "must not be blank");
    }

    @Test
    void compositeNeedsTwoToTenChildren() {
        invalid("{\"ruleType\":\"COMPOSITE\"," + BASE + FLAGS + ",\"rules\":[" + presence() + "]}", "2 to 10 items");
        RuleInput r = parse("{\"ruleType\":\"COMPOSITE\"," + BASE + FLAGS + ",\"rules\":[" + presence() + ","
                + presence() + "]}");
        assertThat(r.strategy()).isEqualTo(Strategy.ALL);
        assertThat(r.children()).hasSize(2);
    }

    @Test
    void compositeDepthIsLimitedToThree() {
        String level3 = "{\"ruleType\":\"COMPOSITE\"," + BASE + ",\"rules\":[" + presence() + "," + presence() + "]}";
        String level2 = "{\"ruleType\":\"COMPOSITE\"," + BASE + ",\"rules\":[" + level3 + "," + presence() + "]}";
        invalid("{\"ruleType\":\"COMPOSITE\"," + BASE + FLAGS + ",\"rules\":[" + level2 + "," + presence() + "]}",
                "at most 3 levels");
        String okLevel2 = "{\"ruleType\":\"COMPOSITE\"," + BASE + ",\"strategy\":\"AT_LEAST_ONE\",\"rules\":["
                + presence() + "," + presence() + "]}";
        RuleInput r = parse("{\"ruleType\":\"COMPOSITE\"," + BASE + FLAGS + ",\"rules\":[" + okLevel2 + ","
                + presence() + "]}");
        assertThat(r.children().getFirst().strategy()).isEqualTo(Strategy.AT_LEAST_ONE);
    }

    @Test
    void eidasRule() {
        String eidas = "{\"ruleType\":\"EIDAS\"," + BASE + FLAGS + "," + DT
                + ",\"eidasPersonType\":\"NATURAL_PERSON\",\"eidasAttribute\":{\"id\":\"5e1d0a5a-7c1b-4e0f-a1d2-000000000001\"}"
                + ",\"eidasAttributeCondition\":\"IS_PRESENT\",\"eidasAttributeValue\":\"dropped\"}";
        RuleInput r = parse(eidas);
        assertThat(r.condition()).isEqualTo(Condition.IS_PRESENT);
        assertThat(r.value()).isNull();
        assertThat(r.usesEidas()).isTrue();
        invalid(eidas.replace("NATURAL_PERSON", "LEGAL_PERSON"), "does not belong to eidasPersonType");
        invalid(eidas.replace("000000000001", "999999999999"), "Unknown eIDAS attribute");
        invalid(eidas.replace("\"IS_PRESENT\",\"eidasAttributeValue\":\"dropped\"", "\"CONTAINS\""), "is required");
    }

    @Test
    void unknownTypeAndProperty() {
        invalid("{\"ruleType\":\"MAGIC\"," + BASE + FLAGS + "}", "unknown value");
        invalid("{\"ruleType\":\"DOCUMENT_PRESENCE_CHECK\"," + BASE + FLAGS + "," + DT + ",\"x\":1}", "not accepted");
    }
}
