package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.springframework.stereotype.Component;

/**
 * The schema validator (glossary): runs stages 2 to 4 of D22 in order and stops at the first
 * failure. Stage 1 (the upload check) runs earlier, before the conflict checks (D55).
 */
@Component
public class SchemaDefinitionValidator {

    private final TurtleSyntaxValidator syntaxValidator;
    private final SemanticValidator semanticValidator;
    private final DefaultPropertiesValidator defaultPropertiesValidator;
    private final SearchShapesValidator searchShapesValidator;

    /**
     * @param syntaxValidator stage 2
     * @param semanticValidator stage 3
     * @param defaultPropertiesValidator stage 4 for RESOURCE
     * @param searchShapesValidator stage 4 for SEARCH
     */
    public SchemaDefinitionValidator(
            TurtleSyntaxValidator syntaxValidator,
            SemanticValidator semanticValidator,
            DefaultPropertiesValidator defaultPropertiesValidator,
            SearchShapesValidator searchShapesValidator) {
        this.syntaxValidator = syntaxValidator;
        this.semanticValidator = semanticValidator;
        this.defaultPropertiesValidator = defaultPropertiesValidator;
        this.searchShapesValidator = searchShapesValidator;
    }

    /**
     * @param content the Turtle bytes
     * @param schemaType the schema type
     * @param resourceType the expected resource type; ignored for SEARCH
     * @return the parsed definition and its warnings
     * @throws eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException on the first failing stage
     */
    public ValidatedDefinition validate(byte[] content, SchemaType schemaType, ResourceType resourceType) {
        Model model = syntaxValidator.parse(content);
        List<ValidationIssue> warnings = semanticValidator.validate(model);
        if (schemaType == SchemaType.SEARCH) {
            searchShapesValidator.validate(model);
        } else {
            defaultPropertiesValidator.validate(model, resourceType);
        }
        return new ValidatedDefinition(model, warnings);
    }

    /**
     * @param model the parsed schema definition, with its prefixes
     * @param warnings semantic validation warnings
     */
    public record ValidatedDefinition(Model model, List<ValidationIssue> warnings) {}
}
