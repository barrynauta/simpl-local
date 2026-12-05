import eu.europa.esig.dss.enumerations.DigestAlgorithm;
import eu.europa.esig.dss.enumerations.JWSSerializationType;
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

/** Writes the two eIDAS test documents of D69: one validly signed (JAdES, flattened JSON), one tampered. */
public class SignEidas {

    public static void main(String[] args) throws Exception {
        Path p12 = Path.of(args[0]);
        Path outDir = Path.of(args[1]);
        String payload = """
                {"personType":"NATURAL_PERSON","attributes":[
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/PersonIdentifier","friendlyName":"PersonIdentifier","value":"IT/EU/TEST-EIDAS1"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/CurrentFamilyName","friendlyName":"FamilyName","value":"Rossi"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/CurrentGivenName","friendlyName":"FirstName","value":"Giulia"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/DateOfBirth","friendlyName":"DateOfBirth","value":"1985-03-14"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/Nationality","friendlyName":"Nationality","value":"IT"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/CountryOfResidence","friendlyName":"CountryOfResidence","value":"IT"},
                {"uri":"http://eidas.europa.eu/attributes/naturalperson/EmailAddress","friendlyName":"EmailAddress","value":"eidas1@example.org"}]}"""
                .replace("\n", "");
        try (Pkcs12SignatureToken token = new Pkcs12SignatureToken(p12.toFile(),
                new KeyStore.PasswordProtection("changeit".toCharArray()))) {
            DSSPrivateKeyEntry key = token.getKeys().get(0);
            JAdESSignatureParameters params = new JAdESSignatureParameters();
            params.setSignatureLevel(SignatureLevel.JAdES_BASELINE_B);
            params.setSignaturePackaging(SignaturePackaging.ENVELOPING);
            params.setJwsSerializationType(JWSSerializationType.FLATTENED_JSON_SERIALIZATION);
            params.setDigestAlgorithm(DigestAlgorithm.SHA256);
            params.setSigningCertificate(key.getCertificate());
            params.setCertificateChain(key.getCertificateChain());
            JAdESService service = new JAdESService(new CommonCertificateVerifier());
            DSSDocument document = new InMemoryDocument(payload.getBytes(StandardCharsets.UTF_8));
            ToBeSigned toBeSigned = service.getDataToSign(document, params);
            SignatureValue value = token.sign(toBeSigned, params.getDigestAlgorithm(), key);
            DSSDocument signed = service.signDocument(document, params, value);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            signed.writeTo(out);
            String valid = out.toString(StandardCharsets.UTF_8);
            Files.writeString(outDir.resolve("eidas-valid.json"), valid);
            String original = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
            String forged = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payload.replace("\"Rossi\"", "\"Bianchi\"").getBytes(StandardCharsets.UTF_8));
            if (!valid.contains(original)) {
                throw new IllegalStateException("payload not found in the signed document");
            }
            Files.writeString(outDir.resolve("eidas-tampered.json"), valid.replace(original, forged));
        }
    }
}
