package eu.simpl.onboarding.eidas;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The eIDAS test documents of the stack, signed by tools/eidas-signer, against the test trust list (D69). */
class EidasTest {

    private static final Path FILES = Path.of("..", "stack", "wiremock", "__files");

    private static EidasVerifier verifier() {
        String trustList = Path.of("..", "stack", "eidas", "trust-list.pem")
                .toAbsolutePath()
                .toString();
        OnboardingProperties props = new OnboardingProperties(
                0,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                0,
                0,
                0,
                true,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new OnboardingProperties.Eidas(trustList));
        return new EidasVerifier(props);
    }

    @Test
    void validDocumentVerifiesAndTamperedDoesNot() throws Exception {
        EidasVerifier v = verifier();
        assertThat(v.verify(Files.readAllBytes(FILES.resolve("eidas-valid.json"))))
                .isTrue();
        assertThat(v.verify(Files.readAllBytes(FILES.resolve("eidas-tampered.json"))))
                .isFalse();
        assertThat(v.verify("{}".getBytes(StandardCharsets.UTF_8))).isFalse();
        assertThat(v.verify("not json".getBytes(StandardCharsets.UTF_8))).isFalse();
    }

    @Test
    void parsesSignedAndUnsignedDocuments() throws Exception {
        EidasDocument signed = EidasDocument.parse(Files.readAllBytes(FILES.resolve("eidas-valid.json")))
                .orElseThrow();
        assertThat(signed.signed()).isTrue();
        assertThat(signed.attributes()).isNotEmpty();
        EidasDocument plain = EidasDocument.parse(("{\"personType\":\"NATURAL_PERSON\",\"attributes\":[{\"uri\":"
                                + "\"http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName\",\"friendlyName\":"
                                + "\"FamilyName\",\"value\":\"Rossi\"}]}")
                        .getBytes(StandardCharsets.UTF_8))
                .orElseThrow();
        assertThat(plain.signed()).isFalse();
        assertThat(plain.find("http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName", null))
                .hasValueSatisfying(val -> assertThat(val.display()).contains("Rossi"));
        assertThat(EidasDocument.parse("[]".getBytes(StandardCharsets.UTF_8))).isEmpty();
    }

    @Test
    void catalogueLookups() {
        assertThat(EidasCatalogue.all()).hasSizeGreaterThan(20);
        EidasCatalogue.Attribute first = EidasCatalogue.all().get(0);
        assertThat(EidasCatalogue.byId(first.id())).contains(first);
        assertThat(EidasCatalogue.byUri(first.uri())).contains(first);
        assertThat(EidasCatalogue.byFriendlyName(first.friendlyName())).isPresent();
        assertThat(EidasCatalogue.byUri("urn:nothing")).isEmpty();
    }
}
