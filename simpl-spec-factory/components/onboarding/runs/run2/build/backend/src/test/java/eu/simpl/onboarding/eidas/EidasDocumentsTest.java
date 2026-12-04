package eu.simpl.onboarding.eidas;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.onboarding.config.OnboardingProperties;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** D18 structure check and D69 signature check with EU DSS against the test trust list. */
class EidasDocumentsTest {

    static final Path STUBS = Path.of("..", "stubs");

    static EidasDocuments withTrustList(String trustList) {
        OnboardingProperties props = new OnboardingProperties(null, null, null, null, null, null, null, null, null,
                null, null, null, 10, 20, 10485760, 15728640, true, trustList, "localhost", "", 8, 1000);
        return new EidasDocuments(props);
    }

    static byte[] fixture(String name) throws Exception {
        return Files.readAllBytes(STUBS.resolve("__files/eidas/" + name));
    }

    @Test
    void validDocumentIsVerified() throws Exception {
        EidasDocuments eidas = withTrustList(STUBS.resolve("certs/eidas-tl-ca.pem").toString());
        assertThat(eidas.verify(fixture("eidas-valid.json"))).isTrue();
    }

    @Test
    void tamperedDocumentIsNotVerified() throws Exception {
        EidasDocuments eidas = withTrustList(STUBS.resolve("certs/eidas-tl-ca.pem").toString());
        assertThat(eidas.verify(fixture("eidas-tampered.json"))).isFalse();
    }

    @Test
    void untrustedSignerIsNotVerified() throws Exception {
        EidasDocuments eidas = withTrustList(STUBS.resolve("certs/test-ca.pem").toString());
        assertThat(eidas.verify(fixture("eidas-valid.json"))).isFalse();
    }

    @Test
    void noTrustListMeansUnverified() throws Exception {
        assertThat(withTrustList("").verify(fixture("eidas-valid.json"))).isFalse();
    }

    @Test
    void parsesSignedPayloadWithMultiValuedAttribute() throws Exception {
        var parsed = withTrustList("").parse(fixture("eidas-valid.json")).orElseThrow();
        assertThat(parsed.signed()).isTrue();
        assertThat(parsed.personType()).isEqualTo("NATURAL_PERSON");
        assertThat(parsed.attributes()).extracting(EidasDocuments.Attribute::value).contains("BE", "NL", "Eidas");
    }

    @Test
    void refusesNonObjectsAndMissingAttributes() {
        EidasDocuments eidas = withTrustList("");
        assertThat(eidas.parse("[1,2]".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(eidas.parse("{\"x\":1}".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(eidas.parse("not json".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(eidas.parse("{\"attributes\":[{\"uri\":\"u\",\"value\":\"v\"}]}".getBytes(StandardCharsets.UTF_8)))
                .isPresent();
    }
}
