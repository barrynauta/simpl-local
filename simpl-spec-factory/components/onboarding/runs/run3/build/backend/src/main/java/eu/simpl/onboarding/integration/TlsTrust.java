package eu.simpl.onboarding.integration;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Collection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * SSL context that trusts the JDK default authorities plus the certificates of an optional PEM file (D60: the test CA
 * of the validation stub). No host name override: verification stays on.
 */
public final class TlsTrust {

    private TlsTrust() {}

    public static SSLContext context(String extraCaFile) {
        try {
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new javax.net.ssl.TrustManager[] {trustManager(extraCaFile)}, null);
            return context;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Cannot build the TLS context", e);
        }
    }

    static X509TrustManager trustManager(String extraCaFile) throws GeneralSecurityException {
        KeyStore store = KeyStore.getInstance(KeyStore.getDefaultType());
        try {
            store.load(null, null);
        } catch (IOException e) {
            throw new GeneralSecurityException(e);
        }
        int i = 0;
        for (X509Certificate cert : defaultTrustManager().getAcceptedIssuers()) {
            store.setCertificateEntry("default-" + i++, cert);
        }
        for (Certificate cert : readPem(extraCaFile)) {
            store.setCertificateEntry("extra-" + i++, cert);
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(store);
        return (X509TrustManager) tmf.getTrustManagers()[0];
    }

    private static X509TrustManager defaultTrustManager() throws GeneralSecurityException {
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init((KeyStore) null);
        return (X509TrustManager) tmf.getTrustManagers()[0];
    }

    /** Reads every certificate of a PEM file; an empty or absent setting gives none. */
    public static Collection<? extends Certificate> readPem(String file) throws GeneralSecurityException {
        if (file == null || file.isBlank()) {
            return java.util.List.of();
        }
        try (InputStream in = Files.newInputStream(Path.of(file))) {
            return CertificateFactory.getInstance("X.509").generateCertificates(in);
        } catch (IOException e) {
            throw new GeneralSecurityException("Cannot read certificate file " + file, e);
        }
    }
}
