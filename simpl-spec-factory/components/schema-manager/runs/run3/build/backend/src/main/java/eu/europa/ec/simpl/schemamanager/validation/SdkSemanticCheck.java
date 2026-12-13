package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.config.SchemaManagerProperties;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ProblemType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.semantic.validation.SemanticValidationException;
import eu.europa.ec.simpl.semantic.validation.SemanticValidationService;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationIssue;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationOptions;
import eu.europa.ec.simpl.semantic.validation.model.SemanticValidationResult;
import eu.europa.ec.simpl.semantic.validation.namespace.SemanticNamespaceSettings;
import eu.europa.ec.simpl.semantic.validation.resolver.SemanticReferenceResolver;
import eu.europa.ec.simpl.semantic.validation.vocabulary.VocabularyManagerSemanticReferenceResolver;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.apache.jena.rdf.model.Model;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Semantic validation with the simpl-semantic-validation-sdk against the Vocabulary Manager, as
 * upstream does (D23). Which namespaces are local, skipped or external is the SDK's behaviour.
 */
@Component
public class SdkSemanticCheck implements SemanticCheck {

    static final String PREFIX = "Semantic Validation Error: ";

    private final SemanticValidationService service;
    private final SemanticValidationOptions options;
    private final SemanticReferenceResolver resolver;

    @Autowired
    public SdkSemanticCheck(SchemaManagerProperties properties) {
        this(new SemanticValidationService(), properties);
    }

    SdkSemanticCheck(SemanticValidationService service, SchemaManagerProperties properties) {
        SchemaManagerProperties.Vocabulary vocabulary = properties.vocabulary();
        SemanticNamespaceSettings settings = new SemanticNamespaceSettings(
                vocabulary.internalVocabularyBase(),
                SemanticNamespaceSettings.defaults().standardNamespaceAllowlist());
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(vocabulary.connectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        this.service = service;
        this.options = new SemanticValidationOptions(
                SemanticValidationOptions.DEFAULT_OWL_REASONER_ENABLED,
                SemanticValidationOptions.DEFAULT_OWL_REASONER_MAX_INPUT_STATEMENTS,
                settings,
                SemanticValidationOptions.DEFAULT_EXTERNAL_TERM_VALIDATION_ENABLED);
        this.resolver = new VocabularyManagerSemanticReferenceResolver(
                URI.create(vocabulary.baseUrl()), settings, httpClient, positive(vocabulary.requestTimeout()));
    }

    SdkSemanticCheck(
            SemanticValidationService service, SemanticValidationOptions options, SemanticReferenceResolver resolver) {
        this.service = service;
        this.options = options;
        this.resolver = resolver;
    }

    private static Duration positive(Duration duration) {
        return duration.isZero() || duration.isNegative() ? Duration.ofSeconds(10) : duration;
    }

    @Override
    public List<ValidationIssue> validate(Model model) {
        SemanticValidationResult result;
        try {
            result = service.validate(model, options, resolver);
        } catch (SemanticValidationException e) {
            List<ValidationIssue> issues =
                    e.issues().stream().map(SdkSemanticCheck::toIssue).toList();
            throw ProblemException.badRequest(
                    PREFIX + issues.size() + " semantic validation error(s) found in the schema definition.", issues);
        } catch (RuntimeException e) {
            // Logged once, by the exception handler (CODE-42).
            throw new ProblemException(
                    ProblemType.SERVICE_UNAVAILABLE,
                    "Semantic validation is not available: the Vocabulary Manager did not answer. Please try again later.",
                    List.of(),
                    e);
        }
        return result.warnings().stream().map(SdkSemanticCheck::toIssue).toList();
    }

    static ValidationIssue toIssue(SemanticValidationIssue issue) {
        return new ValidationIssue(issue.code(), issue.description(), issue.location());
    }
}
