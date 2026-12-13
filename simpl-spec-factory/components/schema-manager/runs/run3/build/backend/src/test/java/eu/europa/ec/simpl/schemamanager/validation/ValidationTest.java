package eu.europa.ec.simpl.schemamanager.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.support.Fixtures;
import java.nio.charset.StandardCharsets;
import org.apache.jena.rdf.model.Model;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ValidationTest {

    private final SyntaxCheck syntax = new SyntaxCheck();
    private final DefaultPropertyCheck defaults = new DefaultPropertyCheck();
    private final UploadCheck upload = new UploadCheck();
    private final SearchShapesCheck shapes = new SearchShapesCheck();

    private static SchemaUpload file(String name, String content) {
        return new SchemaUpload(name, "text/turtle", content.getBytes(StandardCharsets.UTF_8));
    }

    private Model parse(String content) {
        return syntax.parse(file("a.ttl", content));
    }

    private String defaultsError(String content, ResourceType type) {
        try {
            defaults.check(parse(content), type);
            return null;
        } catch (ProblemException e) {
            assertThat(e.getMessage()).startsWith(DefaultPropertyCheck.PREFIX);
            assertThat(e.issues()).isNotEmpty();
            return e.getMessage();
        }
    }

    @ParameterizedTest
    @CsvSource({"Data,DATA", "Application,APPLICATION", "Infrastructure,INFRASTRUCTURE"})
    void validResourceSchemaPassesForItsType(String label, ResourceType type) {
        assertThatCode(() -> defaults.check(parse(Fixtures.resource(label, "x")), type))
                .doesNotThrowAnyException();
    }

    @Test
    void defaultPropertyFailures() {
        String valid = Fixtures.resource("Data", "x");
        assertThat(defaultsError(valid, ResourceType.APPLICATION)).isNotNull();
        assertThat(defaultsError(
                        valid.replace("@prefix skos: <http://www.w3.org/2004/02/skos/core#> .\n", "")
                                .replace(" ; skos:note \"x\"", ""),
                        ResourceType.DATA))
                .contains("skos");
        assertThat(defaultsError(
                        valid.replace("<http://www.w3.org/2001/XMLSchema#>", "<urn:wrong#>"), ResourceType.DATA))
                .contains("xsd");
        assertThat(defaultsError(
                        valid.replace("sh:path simpl:edcConnector", "sh:path simpl:somethingElse"), ResourceType.DATA))
                .contains("edcConnector");
        assertThat(defaultsError(
                        valid.replace("sh:path dcterms:identifier", "sh:path dcterms:other"), ResourceType.DATA))
                .contains("identifier");
        assertThat(defaultsError(
                        valid.replace("sh:targetClass simpl:DataOffering", "sh:targetClass simpl:Other"),
                        ResourceType.DATA))
                .isNotNull();
        String twoShapes = valid + "\nsimpl:ApplicationOfferingShape a sh:NodeShape ; sh:targetClass"
                + " simpl:ApplicationOffering .\n";
        assertThat(defaultsError(twoShapes, ResourceType.DATA)).isNotNull();
    }

    @Test
    void syntaxErrorsCarryIssues() {
        assertThatThrownBy(() -> parse("@prefix x: <urn:x#> . x:a x:b ."))
                .isInstanceOf(ProblemException.class)
                .hasMessageStartingWith(SyntaxCheck.PREFIX);
        assertThatThrownBy(() -> parse("@prefix x: <urn:x#> . x:a x:b x:c ."))
                .isInstanceOf(ProblemException.class)
                .hasMessageStartingWith(SyntaxCheck.PREFIX);
    }

    @Test
    void uploadChecks() {
        assertThatThrownBy(() -> upload.check(file("a.json", "{}"))).hasMessage(UploadCheck.INVALID_EXTENSION);
        assertThatThrownBy(() -> upload.check(file(null, "{}"))).hasMessage(UploadCheck.INVALID_EXTENSION);
        assertThatThrownBy(() -> upload.check(new SchemaUpload(
                        "a.ttl", "application/pdf", "%PDF-1.7\n%âã".getBytes(StandardCharsets.ISO_8859_1))))
                .hasMessageStartingWith(UploadCheck.MEDIA_TYPE_ERROR);
        assertThatCode(() -> upload.check(file("A.TTL", Fixtures.search()))).doesNotThrowAnyException();
    }

    @Test
    void searchShapes() {
        assertThatCode(() -> shapes.check(parse(Fixtures.search()))).doesNotThrowAnyException();
        assertThatThrownBy(() -> shapes.check(parse("@prefix x: <urn:x#> . x:a x:b x:c .")))
                .hasMessageStartingWith(SearchShapesCheck.PREFIX);
    }
}
