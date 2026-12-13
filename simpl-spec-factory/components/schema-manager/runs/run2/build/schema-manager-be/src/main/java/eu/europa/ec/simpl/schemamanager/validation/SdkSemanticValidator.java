package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.semantic.validation.SemanticValidationException;
import eu.europa.ec.simpl.semantic.validation.SemanticValidationService;
import eu.europa.ec.simpl.semantic.validation.model.IssueSeverity;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationIssue;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationOptions;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationResult;
import eu.europa.ec.simpl.semantic.validation.resolver.SemanticReferenceResolver;
import java.util.ArrayList;
import java.util.List;
import org.apache.jena.rdf.model.Model;

/**
 * Semantic validation with the simpl-semantic-validation-sdk, as upstream does (D23). Which
 * namespaces are internal, skipped or failing is the SDK's behaviour.
 */
public class SdkSemanticValidator implements SemanticValidator {

    private final SemanticValidationService service;
    private final SemanticValidationOptions options;
    private final SemanticReferenceResolver resolver;

    /**
     * @param service the SDK service
     * @param options the SDK options
     * @param resolver the resolver that calls the Vocabulary Manager
     */
    public SdkSemanticValidator(
            SemanticValidationService service, SemanticValidationOptions options, SemanticReferenceResolver resolver) {
        this.service = service;
        this.options = options;
        this.resolver = resolver;
    }

    @Override
    public List<ValidationIssue> validate(Model model) {
        SemanticValidationResult result;
        try {
            result = service.validate(model, options, resolver);
        } catch (SemanticValidationException e) {
            List<ValidationIssue> errors = toIssues(e.issues());
            throw new InvalidRequestException(PREFIX + summary(errors), errors);
        }
        List<ValidationIssue> errors = new ArrayList<>();
        List<ValidationIssue> warnings = new ArrayList<>();
        for (SemanticValidationIssue issue : result.warnings()) {
            (issue.severity() == IssueSeverity.ERROR ? errors : warnings).add(toIssue(issue));
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(PREFIX + summary(errors), errors);
        }
        return warnings;
    }

    private static String summary(List<ValidationIssue> errors) {
        if (errors.isEmpty()) {
            return "the schema definition is not semantically valid";
        }
        String first = errors.get(0).description();
        return errors.size() == 1 ? first : first + " (and " + (errors.size() - 1) + " more issue(s))";
    }

    private static List<ValidationIssue> toIssues(List<SemanticValidationIssue> issues) {
        return issues == null
                ? List.of()
                : issues.stream().map(SdkSemanticValidator::toIssue).toList();
    }

    private static ValidationIssue toIssue(SemanticValidationIssue issue) {
        return new ValidationIssue(issue.code(), issue.description(), issue.location());
    }
}
