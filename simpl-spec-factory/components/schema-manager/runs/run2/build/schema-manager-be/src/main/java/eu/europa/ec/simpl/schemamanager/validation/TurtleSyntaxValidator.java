package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.io.ByteArrayInputStream;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFParser;
import org.apache.jena.riot.RiotException;
import org.apache.jena.riot.system.ErrorHandlerFactory;
import org.apache.jena.vocabulary.RDF;
import org.springframework.stereotype.Component;

/**
 * Stage 2 of schema validation (D22, glossary 'Syntactic validation'): the file parses as Turtle
 * and holds at least one sh:NodeShape.
 */
@Component
public class TurtleSyntaxValidator {

    /** Detail prefix of syntax errors (SIMPL-14795, D22). */
    public static final String PREFIX = "Syntax Error: ";

    /** Base IRI for relative IRIs in an upload; uploads should not use relative IRIs. */
    static final String BASE_IRI = "https://schema-manager.invalid/upload/";

    /**
     * @param content the Turtle bytes
     * @return the parsed model, with the prefixes of the upload
     * @throws InvalidRequestException with detail 'Syntax Error: ...' when the file is not valid
     */
    public Model parse(byte[] content) {
        Model model = ModelFactory.createDefaultModel();
        try {
            RDFParser.create()
                    .source(new ByteArrayInputStream(content))
                    .lang(Lang.TURTLE)
                    .base(BASE_IRI)
                    .errorHandler(ErrorHandlerFactory.errorHandlerStrictNoLogging)
                    .parse(model);
        } catch (RiotException e) {
            String message = e.getMessage() == null ? "the file is not valid Turtle" : e.getMessage();
            throw new InvalidRequestException(
                    PREFIX + message, List.of(new ValidationIssue("syntaxError", message, "schemaFile")));
        }
        if (!model.contains(null, RDF.type, ShaclTerms.NODE_SHAPE)) {
            String message = "the schema definition contains no sh:NodeShape";
            throw new InvalidRequestException(
                    PREFIX + message, List.of(new ValidationIssue("noNodeShape", message, "schemaFile")));
        }
        return model;
    }
}
