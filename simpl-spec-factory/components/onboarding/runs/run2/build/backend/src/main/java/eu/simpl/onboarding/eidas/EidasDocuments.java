package eu.simpl.onboarding.eidas;

import eu.europa.esig.dss.diagnostic.CertificateWrapper;
import eu.europa.esig.dss.diagnostic.DiagnosticData;
import eu.europa.esig.dss.diagnostic.SignatureWrapper;
import eu.europa.esig.dss.enumerations.MimeTypeEnum;
import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.model.x509.CertificateToken;
import eu.europa.esig.dss.spi.DSSUtils;
import eu.europa.esig.dss.spi.validation.CommonCertificateVerifier;
import eu.europa.esig.dss.spi.x509.CommonTrustedCertificateSource;
import eu.europa.esig.dss.validation.SignedDocumentValidator;
import eu.europa.esig.dss.validation.reports.Reports;
import eu.simpl.onboarding.config.OnboardingProperties;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The Tier 1 eIDAS document (D18, D69). The provider sends a JAdES signature in JSON flattened serialization whose
 * payload is {personType, attributes: [{uri, friendlyName, value}]}. The signature is checked with the EU DSS
 * library against the trust list of the environment (ONBOARDING_EIDAS_TRUST_LIST: a PEM file of trust anchors).
 * A document that fails the check is kept but marked unverified; rules on it end FAULT.
 */
@Component
public class EidasDocuments {

    private static final Logger LOG = LoggerFactory.getLogger(EidasDocuments.class);
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    /** One attribute value of the document. */
    public record Attribute(String uri, String friendlyName, String value) {
    }

    /** The parsed payload; signed tells whether a JAdES envelope was present. */
    public record Parsed(String personType, List<Attribute> attributes, boolean signed) {
    }

    private final List<CertificateToken> anchors;

    public EidasDocuments(OnboardingProperties props) {
        this.anchors = loadAnchors(props.eidasTrustList());
    }

    /** Structural check of D18: a JSON object with the attribute structure; empty when it does not hold. */
    public Optional<Parsed> parse(byte[] document) {
        try {
            JsonNode root = MAPPER.readTree(document);
            if (root == null || !root.isObject()) {
                return Optional.empty();
            }
            boolean signed = root.has("payload") && (root.has("signature") || root.has("signatures"));
            JsonNode payload = root;
            if (signed) {
                if (!root.path("payload").isString()) {
                    return Optional.empty();
                }
                byte[] raw = Base64.getUrlDecoder().decode(root.path("payload").asString());
                payload = MAPPER.readTree(raw);
            }
            String personType = payloadPersonType(payload);
            return attributes(payload).map(list -> new Parsed(personType, list, signed));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String payloadPersonType(JsonNode payload) {
        return payload.path("personType").isString() ? payload.path("personType").asString() : null;
    }

    private static Optional<List<Attribute>> attributes(JsonNode payload) {
        if (payload == null || !payload.isObject() || !payload.path("attributes").isArray()) {
            return Optional.empty();
        }
        List<Attribute> out = new ArrayList<>();
        for (JsonNode a : payload.path("attributes")) {
            if (!a.isObject() || !(a.path("uri").isString() || a.path("friendlyName").isString())) {
                return Optional.empty();
            }
            String uri = a.path("uri").isString() ? a.path("uri").asString() : null;
            String friendly = a.path("friendlyName").isString() ? a.path("friendlyName").asString() : null;
            JsonNode value = a.path("value");
            if (value.isString()) {
                out.add(new Attribute(uri, friendly, value.asString()));
            } else if (value.isArray()) {
                for (JsonNode v : value) {
                    if (!v.isString()) {
                        return Optional.empty();
                    }
                    out.add(new Attribute(uri, friendly, v.asString()));
                }
            } else if (value.isMissingNode() || value.isNull()) {
                out.add(new Attribute(uri, friendly, null));
            } else {
                return Optional.empty();
            }
        }
        return Optional.of(out);
    }

    /** D69: the JAdES signature is intact and its signing certificate chains to a trust anchor. */
    public boolean verify(byte[] document) {
        if (anchors.isEmpty()) {
            LOG.warn("no eIDAS trust list configured; the document stays unverified");
            return false;
        }
        try {
            DSSDocument dss = new InMemoryDocument(document, "eidas.json", MimeTypeEnum.JSON);
            SignedDocumentValidator validator = SignedDocumentValidator.fromDocument(dss);
            CommonCertificateVerifier verifier = new CommonCertificateVerifier();
            CommonTrustedCertificateSource trusted = new CommonTrustedCertificateSource();
            anchors.forEach(trusted::addCertificate);
            verifier.setTrustedCertSources(trusted);
            verifier.setAIASource(null);
            validator.setCertificateVerifier(verifier);
            Reports reports = validator.validateDocument();
            DiagnosticData data = reports.getDiagnosticData();
            List<SignatureWrapper> signatures = data.getSignatures();
            if (signatures.isEmpty()) {
                return false;
            }
            for (SignatureWrapper signature : signatures) {
                boolean intact = signature.isSignatureIntact() && signature.isSignatureValid();
                boolean trustedChain = signature.getCertificateChain().stream().anyMatch(CertificateWrapper::isTrusted);
                if (!intact || !trustedChain) {
                    return false;
                }
            }
            return true;
        } catch (RuntimeException e) {
            LOG.info("eIDAS document could not be verified: {}: {}", e.getClass().getSimpleName(), e.getMessage());
            return false;
        }
    }

    static List<CertificateToken> loadAnchors(String path) {
        if (path == null || path.isBlank()) {
            return List.of();
        }
        try {
            String text = Files.readString(Path.of(path), StandardCharsets.US_ASCII);
            List<CertificateToken> out = new ArrayList<>();
            for (String block : text.split("-----END CERTIFICATE-----")) {
                int start = block.indexOf("-----BEGIN CERTIFICATE-----");
                if (start >= 0) {
                    String pemBlock = block.substring(start) + "-----END CERTIFICATE-----\n";
                    out.add(DSSUtils.loadCertificate(pemBlock.getBytes(StandardCharsets.US_ASCII)));
                }
            }
            return out;
        } catch (Exception e) {
            LOG.error("eIDAS trust list {} could not be read", path);
            return List.of();
        }
    }
}
