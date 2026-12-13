package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.io.ByteArrayInputStream;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFParser;
import org.apache.jena.riot.RiotException;
import org.apache.jena.riot.system.ErrorHandlerFactory;
import org.apache.jena.shacl.vocabulary.SHACL;
import org.apache.jena.vocabulary.RDF;
import org.springframework.stereotype.Component;

/**
 * Check (2) of D22: the file parses as Turtle and declares at least one sh:NodeShape (glossary,
 * syntactic validation). Parsing uses Apache Jena RIOT; nothing is fetched from the network.
 */
@Component
public class SyntaxCheck {

    static final String PREFIX = "Syntax Error: ";
    static final String BASE_IRI = "urn:simpl:schema-manager:base:";

    /**
     * Parses the schema definition.
     *
     * @param upload the uploaded file
     * @return the parsed graph with its prefixes
     * @throws ProblemException 400 with detail 'Syntax Error: ...' when the Turtle is invalid or has no
     *     node shape
     */
    public Model parse(SchemaUpload upload) {
        Model model = ModelFactory.createDefaultModel();
        try {
            RDFParser.create()
                    .source(new ByteArrayInputStream(upload.content()))
                    .lang(Lang.TURTLE)
                    .base(BASE_IRI)
                    .errorHandler(ErrorHandlerFactory.errorHandlerNoLogging)
                    .parse(model);
        } catch (RiotException e) {
            String message = e.getMessage() == null ? "the file is not valid Turtle." : e.getMessage();
            throw ProblemException.badRequest(
                    PREFIX + message, List.of(new ValidationIssue("syntaxError", message, "schemaFile")));
        }
        if (!model.contains(null, RDF.type, model.createResource(SHACL.NodeShape.getURI()))) {
            String message = "The schema definition declares no sh:NodeShape.";
            throw ProblemException.badRequest(
                    PREFIX + message, List.of(new ValidationIssue("noNodeShape", message, "schemaFile")));
        }
        return model;
    }
}
