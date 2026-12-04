package eu.simpl.onboarding.eidas;

import eu.europa.esig.dss.enumerations.JWSSerializationType;
import eu.europa.esig.dss.enumerations.MimeTypeEnum;
import eu.europa.esig.dss.enumerations.SignatureLevel;
import eu.europa.esig.dss.enumerations.SignaturePackaging;
import eu.europa.esig.dss.jades.JAdESSignatureParameters;
import eu.europa.esig.dss.jades.signature.JAdESService;
import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.model.SignatureValue;
import eu.europa.esig.dss.model.ToBeSigned;
import eu.europa.esig.dss.spi.validation.CommonCertificateVerifier;
import eu.europa.esig.dss.token.DSSPrivateKeyEntry;
import eu.europa.esig.dss.token.Pkcs12SignatureToken;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.Base64;

/**
 * Test-only tool (D69): signs the eIDAS test payload with the Tier 1 test signer as JAdES baseline B in JSON
 * flattened serialization, and writes a tampered copy whose payload was changed after signing.
 * Run: java -cp ... eu.simpl.onboarding.eidas.EidasTestDocumentGenerator signer.p12 outDir
 */
public final class EidasTestDocumentGenerator {

    static final String PAYLOAD = """
            {"personType":"NATURAL_PERSON","attributes":[
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/PersonIdentifier","friendlyName":"PersonIdentifier","value":"BE/BE/12345678901"},
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName","friendlyName":"CurrentFamilyName","value":"Eidas"},
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/CurrentGivenName","friendlyName":"CurrentGivenName","value":"Eva"},
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/DateOfBirth","friendlyName":"DateOfBirth","value":"1985-04-12"},
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/Nationality","friendlyName":"Nationality","value":["BE","NL"]},
             {"uri":"http://eidas.europa.eu/attributes/naturalperson/CurrentAddress","friendlyName":"CurrentAddress","value":"Rue de la Loi 200, 1049 Brussels"}
            ]}""".replaceAll("\\n\\s*", "");

    private EidasTestDocumentGenerator() {
    }

    public static void main(String[] args) throws Exception {
        Path p12 = Path.of(args[0]);
        Path out = Path.of(args[1]);
        byte[] signed = sign(p12, PAYLOAD.getBytes(StandardCharsets.UTF_8));
        Files.write(out.resolve("eidas-valid.json"), signed);
        Files.write(out.resolve("eidas-tampered.json"), tamper(signed));
        System.out.println("written to " + out);
    }

    static byte[] sign(Path p12, byte[] payload) throws Exception {
        try (Pkcs12SignatureToken token = new Pkcs12SignatureToken(Files.newInputStream(p12),
                new KeyStore.PasswordProtection("changeit".toCharArray()))) {
            DSSPrivateKeyEntry key = token.getKeys().get(0);
            JAdESSignatureParameters params = new JAdESSignatureParameters();
            params.setSignatureLevel(SignatureLevel.JAdES_BASELINE_B);
            params.setSignaturePackaging(SignaturePackaging.ENVELOPING);
            params.setJwsSerializationType(JWSSerializationType.FLATTENED_JSON_SERIALIZATION);
            params.setSigningCertificate(key.getCertificate());
            params.setCertificateChain(key.getCertificateChain());
            JAdESService service = new JAdESService(new CommonCertificateVerifier());
            DSSDocument doc = new InMemoryDocument(payload, "eidas-payload.json", MimeTypeEnum.JSON);
            ToBeSigned data = service.getDataToSign(doc, params);
            SignatureValue value = token.sign(data, params.getDigestAlgorithm(), key);
            DSSDocument result = service.signDocument(doc, params, value);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            result.writeTo(bytes);
            return bytes.toByteArray();
        }
    }

    /** Replaces the payload with a changed one and keeps the old signature. */
    static byte[] tamper(byte[] signed) {
        String json = new String(signed, StandardCharsets.UTF_8);
        String changed = PAYLOAD.replace("\"Eidas\"", "\"Mallory\"");
        String newPayload = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(changed.getBytes(StandardCharsets.UTF_8));
        String oldPayload = json.replaceAll("(?s).*\"payload\"\\s*:\\s*\"([^\"]+)\".*", "$1");
        return json.replace(oldPayload, newPayload).getBytes(StandardCharsets.UTF_8);
    }
}
