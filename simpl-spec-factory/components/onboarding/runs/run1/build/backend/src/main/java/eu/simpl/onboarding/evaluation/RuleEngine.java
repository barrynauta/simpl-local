package eu.simpl.onboarding.evaluation;

import eu.simpl.onboarding.api.Dtos.RemarkDto;
import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.domain.RuleExecutionStatus;
import eu.simpl.onboarding.reference.EidasCatalogue;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Evaluates one rule tree against the documents of a request (decisions D8, D22, D24). Strategy pattern per rule type.
 * Technical failures give FAULT; business failures give REJECTED.
 */
@Component
public class RuleEngine {

    /** A document of the request as the engine sees it. */
    public record DocumentView(
            UUID id, UUID templateId, DocumentType type, String filename, String mimeType, byte[] content) {
        boolean hasContent() {
            return content != null && content.length > 0;
        }
    }

    /** Outcome of one rule. */
    public record Outcome(RuleExecutionStatus status, List<RemarkDto> remarks) {}

    private final ValidationServiceClient validationService;
    private final EidasCatalogue catalogue;
    private final JsonMapper mapper;

    public RuleEngine(ValidationServiceClient validationService, EidasCatalogue catalogue, JsonMapper mapper) {
        this.validationService = validationService;
        this.catalogue = catalogue;
        this.mapper = mapper;
    }

    /**
     * Evaluates a rule.
     *
     * @param rule the rule snapshot
     * @param documents the documents of the request, by document template id
     * @return the outcome
     */
    public Outcome evaluate(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        try {
            return switch (rule.ruleType()) {
                case DOCUMENT_PRESENCE_CHECK -> presence(rule, documents);
                case DOCUMENT_CONTENT_CHECK -> content(rule, documents);
                case EIDAS -> eidas(rule, documents);
                case COMPOSITE -> composite(rule, documents);
            };
        } catch (RuntimeException e) {
            return fault(rule, "EVALUATION_ERROR", "The rule could not be evaluated");
        }
    }

    private Outcome presence(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        DocumentView document = documents.get(rule.documentTemplateId());
        if (document != null && document.hasContent()) {
            return new Outcome(RuleExecutionStatus.SUCCESS, List.of());
        }
        return rejected(rule, "DOCUMENT_MISSING", "The document has no content");
    }

    private Outcome content(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        DocumentView document = documents.get(rule.documentTemplateId());
        if (document == null || !document.hasContent()) {
            return rejected(rule, "DOCUMENT_MISSING", "The document has no content");
        }
        ValidationServiceClient.Result result = validationService.validate(
                rule.validationUri(),
                rule.name(),
                document.id(),
                document.filename(),
                document.mimeType(),
                document.content());
        return new Outcome(result.status(), result.remarks());
    }

    private Outcome eidas(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        Optional<DocumentView> source = eidasDocument(rule, documents);
        if (source.isEmpty()) {
            return rejected(rule, "EIDAS_DOCUMENT_MISSING", "No eIDAS document has been fetched for this request");
        }
        Optional<EidasDocument> document = EidasDocument.parse(source.get().content(), mapper, catalogue);
        if (document.isEmpty()) {
            return fault(rule, "EIDAS_DOCUMENT_INVALID", "The stored eIDAS document cannot be read");
        }
        List<String> values = document.get().valuesOf(rule.eidasAttributeId());
        if (rule.eidasAttributeCondition().test(values, rule.eidasAttributeValue())) {
            return new Outcome(RuleExecutionStatus.SUCCESS, List.of());
        }
        String name = catalogue
                .byId(rule.eidasAttributeId())
                .map(a -> a.friendlyName())
                .orElse("attribute");
        return rejected(
                rule,
                "EIDAS_CONDITION_NOT_MET",
                "The eIDAS attribute " + name + " does not meet the condition " + rule.eidasAttributeCondition());
    }

    private static Optional<DocumentView> eidasDocument(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        DocumentView linked = documents.get(rule.documentTemplateId());
        if (linked != null && linked.type() == DocumentType.EIDAS && linked.hasContent()) {
            return Optional.of(linked);
        }
        return documents.values().stream()
                .filter(d -> d.type() == DocumentType.EIDAS && d.hasContent())
                .findFirst();
    }

    private Outcome composite(RuleDefinition rule, Map<UUID, DocumentView> documents) {
        List<RuleExecutionStatus> statuses = new ArrayList<>();
        List<RemarkDto> remarks = new ArrayList<>();
        for (RuleDefinition child : rule.children()) {
            Outcome outcome = evaluate(child, documents);
            statuses.add(outcome.status());
            remarks.addAll(outcome.remarks());
        }
        CompositeStrategy strategy = rule.strategy() == null ? CompositeStrategy.ALL : rule.strategy();
        RuleExecutionStatus combined = strategy.combine(statuses);
        return new Outcome(combined, combined == RuleExecutionStatus.SUCCESS ? List.of() : remarks);
    }

    private static Outcome rejected(RuleDefinition rule, String code, String message) {
        return new Outcome(RuleExecutionStatus.REJECTED, List.of(new RemarkDto(code, message, rule.name())));
    }

    private static Outcome fault(RuleDefinition rule, String code, String message) {
        return new Outcome(RuleExecutionStatus.FAULT, List.of(new RemarkDto(code, message, rule.name())));
    }
}
