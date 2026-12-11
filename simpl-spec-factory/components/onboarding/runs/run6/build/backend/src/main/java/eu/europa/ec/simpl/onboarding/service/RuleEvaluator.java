package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.RemarkDto;
import eu.europa.ec.simpl.onboarding.client.ValidatorClient;
import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestRuleEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Evaluates one rule tree against the request's documents (D8, D22, D24). Holds no state and no transaction. */
@Component
public class RuleEvaluator {

    /** What the evaluator may read of one document. */
    public record Doc(String name, String filename, boolean hasContent, byte[] content, Map<UUID, String> eidas) {}

    public record Outcome(ExecutionStatus status, List<RemarkDto> remarks) {}

    private final ValidatorClient validator;

    public RuleEvaluator(ValidatorClient validator) {
        this.validator = validator;
    }

    public Outcome evaluate(RequestRuleEntity rule, Map<UUID, Doc> docs) {
        return switch (rule.ruleType) {
            case DOCUMENT_PRESENCE_CHECK -> presence(rule, docs.get(rule.documentId));
            case DOCUMENT_CONTENT_CHECK -> content(rule, docs.get(rule.documentId));
            case EIDAS -> eidas(rule, docs.get(rule.documentId));
            case COMPOSITE -> composite(rule, docs);
        };
    }

    private static Outcome presence(RequestRuleEntity rule, Doc doc) {
        if (doc != null && doc.hasContent()) {
            return new Outcome(ExecutionStatus.SUCCESS, List.of());
        }
        return rejected(rule, "The document " + docName(doc) + " is missing");
    }

    private Outcome content(RequestRuleEntity rule, Doc doc) {
        if (doc == null || !doc.hasContent()) {
            return rejected(rule, "The document " + docName(doc) + " is missing");
        }
        ValidatorClient.Result r = validator.validate(
                rule.validationUri, rule.name, doc.filename() != null ? doc.filename() : doc.name(), doc.content());
        return new Outcome(r.status(), r.remarks());
    }

    static Outcome eidas(RequestRuleEntity rule, Doc doc) {
        if (doc == null || !doc.hasContent() || doc.eidas() == null) {
            return rejected(rule, "No eIDAS data was retrieved for this request");
        }
        String value = doc.eidas().get(rule.eidasAttributeId);
        if (rule.eidasCondition == EidasCondition.IS_PRESENT) {
            return value != null && !value.isEmpty()
                    ? new Outcome(ExecutionStatus.SUCCESS, List.of())
                    : rejected(rule, "The eIDAS attribute is not present");
        }
        String expected = rule.eidasValue == null ? "" : rule.eidasValue;
        return value != null && value.contains(expected)
                ? new Outcome(ExecutionStatus.SUCCESS, List.of())
                : rejected(rule, "The eIDAS attribute does not contain the expected value");
    }

    private Outcome composite(RequestRuleEntity rule, Map<UUID, Doc> docs) {
        List<Outcome> results = new ArrayList<>();
        for (RequestRuleEntity child : rule.children) {
            results.add(evaluate(child, docs));
        }
        List<RemarkDto> remarks = new ArrayList<>();
        results.forEach(o -> remarks.addAll(o.remarks()));
        return new Outcome(
                combine(rule.strategy, results.stream().map(Outcome::status).toList()), remarks);
    }

    /** ALL: REJECTED over FAULT over SUCCESS. AT_LEAST_ONE: SUCCESS over REJECTED over FAULT (D8). */
    public static ExecutionStatus combine(CompositeStrategy strategy, List<ExecutionStatus> children) {
        if (strategy == CompositeStrategy.AT_LEAST_ONE) {
            if (children.contains(ExecutionStatus.SUCCESS)) {
                return ExecutionStatus.SUCCESS;
            }
            return children.contains(ExecutionStatus.REJECTED) ? ExecutionStatus.REJECTED : ExecutionStatus.FAULT;
        }
        if (children.contains(ExecutionStatus.REJECTED)) {
            return ExecutionStatus.REJECTED;
        }
        if (children.contains(ExecutionStatus.FAULT) || children.isEmpty()) {
            return children.isEmpty() ? ExecutionStatus.SUCCESS : ExecutionStatus.FAULT;
        }
        return ExecutionStatus.SUCCESS;
    }

    private static String docName(Doc doc) {
        return doc == null ? "" : doc.name();
    }

    private static Outcome rejected(RequestRuleEntity rule, String message) {
        return new Outcome(ExecutionStatus.REJECTED, List.of(new RemarkDto("REJECTED", message, rule.name)));
    }
}
