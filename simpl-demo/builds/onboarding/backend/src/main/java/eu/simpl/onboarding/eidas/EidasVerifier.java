package eu.simpl.onboarding.eidas;

import eu.europa.esig.dss.diagnostic.CertificateWrapper;
import eu.europa.esig.dss.diagnostic.DiagnosticData;
import eu.europa.esig.dss.diagnostic.SignatureWrapper;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.model.x509.CertificateToken;
import eu.europa.esig.dss.spi.validation.CommonCertificateVerifier;
import eu.europa.esig.dss.spi.x509.CommonTrustedCertificateSource;
import eu.europa.esig.dss.validation.SignedDocumentValidator;
import eu.europa.esig.dss.validation.reports.Reports;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.integration.TlsTrust;
import java.security.GeneralSecurityException;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Checks the signature of an eIDAS document with the EU DSS library against the configured trust list (D69). A
 * document verifies when its signature is intact and valid and its signing certificate chains to a trusted
 * certificate.
 */
@Component
public class EidasVerifier {

    private static final Logger LOG = LoggerFactory.getLogger(EidasVerifier.class);

    private final CommonTrustedCertificateSource trusted = new CommonTrustedCertificateSource();
    private final boolean hasTrustList;

    public EidasVerifier(OnboardingProperties props) {
        boolean loaded = false;
        try {
            for (Certificate cert : TlsTrust.readPem(props.eidas().trustListFile())) {
                trusted.addCertificate(new CertificateToken((X509Certificate) cert));
                loaded = true;
            }
        } catch (GeneralSecurityException e) {
            LOG.error("Cannot read the eIDAS trust list: {}", e.getMessage());
        }
        this.hasTrustList = loaded;
    }

    public boolean verify(byte[] raw) {
        if (!hasTrustList) {
            return false;
        }
        try {
            SignedDocumentValidator validator = SignedDocumentValidator.fromDocument(new InMemoryDocument(raw));
            CommonCertificateVerifier verifier = new CommonCertificateVerifier();
            verifier.setTrustedCertSources(trusted);
            verifier.setAIASource(null);
            verifier.setOcspSource(null);
            verifier.setCrlSource(null);
            validator.setCertificateVerifier(verifier);
            Reports reports = validator.validateDocument();
            DiagnosticData data = reports.getDiagnosticData();
            List<SignatureWrapper> signatures = data.getSignatures();
            return !signatures.isEmpty() && signatures.stream().allMatch(EidasVerifier::trustedAndIntact);
        } catch (RuntimeException e) {
            LOG.warn(
                    "eIDAS document signature check failed: {}: {}",
                    e.getClass().getSimpleName(),
                    e.getMessage());
            return false;
        }
    }

    private static boolean trustedAndIntact(SignatureWrapper signature) {
        if (!signature.isSignatureIntact() || !signature.isSignatureValid()) {
            return false;
        }
        CertificateWrapper signer = signature.getSigningCertificate();
        if (signer == null) {
            return false;
        }
        if (signer.isTrusted()) {
            return true;
        }
        return signature.getCertificateChain().stream().anyMatch(CertificateWrapper::isTrusted);
    }
}
