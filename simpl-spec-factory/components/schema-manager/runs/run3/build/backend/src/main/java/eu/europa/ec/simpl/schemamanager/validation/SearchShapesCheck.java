package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.shacl.Shapes;
import org.springframework.stereotype.Component;

/**
 * Check (4) of D22 for federated search schemas (D20): the content is a well-formed SHACL shapes
 * graph with at least one shape. No default property check.
 */
@Component
public class SearchShapesCheck {

    static final String PREFIX = "Syntax Error: ";

    /**
     * Parses the graph as SHACL shapes with Apache Jena SHACL.
     *
     * @param model the parsed schema definition
     * @throws ProblemException 400 when the shapes graph is not well-formed or has no shape
     */
    public void check(Model model) {
        Shapes shapes;
        try {
            shapes = Shapes.parse(model.getGraph());
        } catch (RuntimeException e) {
            String message = "the schema definition is not a well-formed SHACL shapes graph: " + e.getMessage();
            throw ProblemException.badRequest(
                    PREFIX + message, List.of(new ValidationIssue("invalidShapesGraph", message, "schemaFile")));
        }
        if (shapes.numShapes() < 1) {
            String message = "the SHACL shapes graph has no shape.";
            throw ProblemException.badRequest(
                    PREFIX + message, List.of(new ValidationIssue("noNodeShape", message, "schemaFile")));
        }
    }
}
