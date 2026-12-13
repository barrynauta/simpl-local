package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;

/** Stage 3 of schema validation (D23): semantic validation against the Vocabulary Manager. */
public interface SemanticValidator {

    /** Detail prefix of semantic errors (SIMPL-14797, D22). */
    String PREFIX = "Semantic Validation Error: ";

    /**
     * @param model the parsed schema definition
     * @return the warnings; they never block
     * @throws eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException with all semantic errors
     */
    List<ValidationIssue> validate(Model model);
}
