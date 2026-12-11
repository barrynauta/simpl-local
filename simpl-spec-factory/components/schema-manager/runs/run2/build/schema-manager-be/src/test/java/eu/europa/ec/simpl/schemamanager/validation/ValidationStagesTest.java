package eu.europa.ec.simpl.schemamanager.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.tika.Tika;
import org.junit.jupiter.api.Test;

/** Unit tests of the four validation stages (D19, D20, D22) without the SDK. */
class ValidationStagesTest {

    private final TurtleSyntaxValidator parser = new TurtleSyntaxValidator();
    private final DefaultPropertiesValidator defaults = new DefaultPropertiesValidator();
    private final UploadCheck upload = new UploadCheck(new Tika());

    private static String data() {
        return Fixtures.text("data-offering.ttl");
    }

    private void assertDefaultsError(String turtle, ResourceType type, String contains) {
        var model = parser.parse(turtle.getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> defaults.validate(model, type))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageStartingWith(DefaultPropertiesValidator.PREFIX)
                .hasMessageContaining(contains);
    }

    @Test
    void validOfferingsPass() {
        for (ResourceType type : ResourceType.values()) {
            var model = parser.parse(Fixtures.offering(type.value()));
            defaults.validate(model, type);
        }
    }

    @Test
    void prefixChecks() {
        assertDefaultsError(
                data().replace("@prefix skos: <http://www.w3.org/2004/02/skos/core#> .\n", "")
                        .replace("skos:example", "sh:description"),
                ResourceType.DATA,
                "the prefix 'skos' is not declared");
        assertDefaultsError(
                data().replace("<http://purl.org/dc/terms/>", "<http://purl.org/dc/elements/1.1/>"),
                ResourceType.DATA,
                "the prefix 'dcterms' must be bound to");
        defaults.validate(
                parser.parse(data().replace("<https://schema.org/>", "<http://schema.org/>")
                        .getBytes(StandardCharsets.UTF_8)),
                ResourceType.DATA);
    }

    @Test
    void offeringShapeChecks() {
        assertDefaultsError(
                data().replace("simpl:DataOfferingShape", "simpl:SomethingShape"),
                ResourceType.DATA,
                "declares no offering shape");
        assertDefaultsError(
                data() + "\nsimpl:ApplicationOfferingShape a sh:NodeShape .\n", ResourceType.DATA, "2 offering shapes");
        assertDefaultsError(data(), ResourceType.INFRASTRUCTURE, "does not match the resource type Infrastructure");
        assertDefaultsError(
                data().replace(
                                "simpl:DataOfferingShape a sh:NodeShape ;",
                                "simpl:DataOfferingShape a sh:PropertyShape ;"),
                ResourceType.DATA,
                "is not a sh:NodeShape");
        assertDefaultsError(
                data().replace("sh:targetClass simpl:DataOffering ;", "sh:targetClass simpl:Other ;"),
                ResourceType.DATA,
                "does not target simpl:DataOffering");
        assertDefaultsError(
                data().replace("sh:path simpl:edcConnector", "sh:path simpl:somethingElse"),
                ResourceType.DATA,
                "lacks the default property edcConnector");
    }

    @Test
    void defaultPropertyChecks() {
        assertDefaultsError(
                data().replace("sh:path simpl:offeringType", "sh:path simpl:kind"),
                ResourceType.DATA,
                "offeringType is missing");
        assertDefaultsError(
                data().replace("sh:path schema:version", "sh:path dcterms:hasVersion"),
                ResourceType.DATA,
                "schema:version is missing");
        var model = parser.parse(Fixtures.bytes("missing-default-property.ttl"));
        try {
            defaults.validate(model, ResourceType.DATA);
        } catch (InvalidRequestException e) {
            List<ValidationIssue> issues = e.issues();
            assertThat(issues).hasSize(1);
            assertThat(issues.get(0).location()).isEqualTo("sh:path dcterms:identifier");
        }
    }

    @Test
    void syntaxStage() {
        assertThatThrownBy(() -> parser.parse(Fixtures.bytes("syntax-error.ttl")))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageStartingWith("Syntax Error: ");
        assertThatThrownBy(() -> parser.parse("<a> <b> <c> .".getBytes(StandardCharsets.UTF_8)))
                .hasMessageContaining("no sh:NodeShape");
        assertThat(parser.parse("@prefix sh: <http://www.w3.org/ns/shacl#> . <a> a sh:NodeShape ."
                                .getBytes(StandardCharsets.UTF_8))
                        .size())
                .isEqualTo(1);
    }

    @Test
    void uploadStage() {
        upload.check("Schema.TTL", Fixtures.offering("Data"));
        assertThatThrownBy(() -> upload.check("schema.ttl.json", Fixtures.offering("Data")))
                .hasMessage("Invalid file extension.");
        assertThatThrownBy(() -> upload.check(null, Fixtures.offering("Data"))).hasMessage("Invalid file extension.");
        assertThatThrownBy(() -> upload.check("a.ttl", new byte[] {'%', 'P', 'D', 'F', '-', '1', '.', '4', '\n'}))
                .hasMessageStartingWith("Media type check error: ");
    }

    @Test
    void searchStage() {
        new SearchShapesValidator().validate(parser.parse(Fixtures.bytes("search.ttl")));
        var bad = parser.parse(("@prefix sh: <http://www.w3.org/ns/shacl#> . <http://e/s> a sh:NodeShape ; "
                        + "sh:property [ sh:path <http://e/p> ; sh:minCount \"many\" ] .")
                .getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> new SearchShapesValidator().validate(bad)).hasMessageStartingWith("Syntax Error: ");
    }

    @Test
    void pipelineStopsAtTheFirstFailingStage() {
        SemanticValidator failing = model -> {
            throw new InvalidRequestException(
                    SemanticValidator.PREFIX + "unknown term",
                    List.of(new ValidationIssue("localReferenceUnavailable", "unknown term", "simpl:x")));
        };
        var pipeline = new SchemaDefinitionValidator(parser, failing, defaults, new SearchShapesValidator());
        assertThatThrownBy(() -> pipeline.validate(
                        Fixtures.bytes("missing-default-property.ttl"), SchemaType.RESOURCE, ResourceType.DATA))
                .hasMessage("Semantic Validation Error: unknown term");
        var passing = new SchemaDefinitionValidator(parser, model -> List.of(), defaults, new SearchShapesValidator());
        assertThat(passing.validate(Fixtures.bytes("search.ttl"), SchemaType.SEARCH, null)
                        .warnings())
                .isEmpty();
        assertThatThrownBy(() -> passing.validate(
                        Fixtures.bytes("missing-default-property.ttl"), SchemaType.RESOURCE, ResourceType.DATA))
                .hasMessageStartingWith("Default Properties Error: ");
    }
}
