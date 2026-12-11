package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.shacl.Shapes;
import org.springframework.stereotype.Component;

/**
 * Stage 4 of schema validation for federated search schemas (D20): a well-formed SHACL shapes
 * graph with at least one shape. There is no default property check for SEARCH.
 */
@Component
public class SearchShapesValidator {

    /**
     * @param model the parsed schema definition
     * @throws InvalidRequestException with detail 'Syntax Error: ...' when the shapes graph is not well formed
     */
    public void validate(Model model) {
        Shapes shapes;
        try {
            shapes = Shapes.parse(model.getGraph());
        } catch (RuntimeException e) {
            throw invalid("the SHACL shapes graph is not well formed: " + e.getMessage(), "shaclShapesInvalid");
        }
        if (shapes.numShapes() == 0) {
            throw invalid("the SHACL shapes graph holds no shape", "noNodeShape");
        }
    }

    private static InvalidRequestException invalid(String message, String code) {
        return new InvalidRequestException(
                TurtleSyntaxValidator.PREFIX + message, List.of(new ValidationIssue(code, message, "schemaFile")));
    }
}
