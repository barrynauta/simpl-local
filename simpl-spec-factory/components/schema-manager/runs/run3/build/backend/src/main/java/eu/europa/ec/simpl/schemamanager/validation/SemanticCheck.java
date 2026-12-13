package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;
import org.apache.jena.rdf.model.Model;

/** Check (3) of D22: semantic validation against the Vocabulary Manager (D23). */
public interface SemanticCheck {

    /**
     * Validates the schema semantics and collects every error before answering.
     *
     * @param model the parsed schema definition
     * @return the warnings, never blocking
     * @throws eu.europa.ec.simpl.schemamanager.domain.ProblemException 400 with all semantic errors in
     *     issues, or 503 when semantic validation cannot run
     */
    List<ValidationIssue> validate(Model model);
}
