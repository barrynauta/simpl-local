package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.springframework.stereotype.Component;

/**
 * The schema validator (glossary): runs checks (2) to (4) of D22 in order and stops at the first
 * failure. Check (1), the upload check, runs earlier, before the conflict checks (D55).
 */
@Component
public class SchemaValidator {

    private final SyntaxCheck syntaxCheck;
    private final SemanticCheck semanticCheck;
    private final DefaultPropertyCheck defaultPropertyCheck;
    private final SearchShapesCheck searchShapesCheck;

    public SchemaValidator(
            SyntaxCheck syntaxCheck,
            SemanticCheck semanticCheck,
            DefaultPropertyCheck defaultPropertyCheck,
            SearchShapesCheck searchShapesCheck) {
        this.syntaxCheck = syntaxCheck;
        this.semanticCheck = semanticCheck;
        this.defaultPropertyCheck = defaultPropertyCheck;
        this.searchShapesCheck = searchShapesCheck;
    }

    /**
     * Validates a schema definition.
     *
     * @param upload the uploaded file (already checked by the upload check)
     * @param schemaType schema type of the target schema
     * @param resourceType resource type for a resource description schema, null for SEARCH
     * @return the validated schema definition with its warnings
     * @throws eu.europa.ec.simpl.schemamanager.domain.ProblemException 400 on the first failing check
     */
    public ValidatedSchema validate(SchemaUpload upload, SchemaType schemaType, ResourceType resourceType) {
        Model model = syntaxCheck.parse(upload);
        List<ValidationIssue> warnings = semanticCheck.validate(model);
        if (schemaType == SchemaType.RESOURCE) {
            defaultPropertyCheck.check(model, resourceType);
        } else {
            searchShapesCheck.check(model);
        }
        return new ValidatedSchema(model, warnings);
    }

    /**
     * A schema definition that passed validation.
     *
     * @param model the graph with its prefixes
     * @param warnings semantic validation warnings
     */
    public record ValidatedSchema(Model model, List<ValidationIssue> warnings) {

        public ValidatedSchema {
            warnings = List.copyOf(warnings);
        }
    }
}
