package eu.europa.ec.simpl.offboarding.support;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import javax.net.ssl.SSLContext;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.GeneralName;
import org.bouncycastle.asn1.x509.GeneralNames;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.pem.PemSslStoreBundle;
import org.springframework.boot.ssl.pem.PemSslStoreDetails;

/** A throwaway test PKI: a CA, a client certificate for the agent calls and a server certificate for a fake agent. */
public final class TestPki {
    public static final String SERVER_HOST = "agent.agents.test";
    private static TestPki instance;
    private static long serial = 1;

    public final Path dir;
    public final X509Certificate ca;
    public final X509Certificate client;
    public final X509Certificate server;

    private TestPki() throws Exception {
        dir = Files.createTempDirectory("offb-pki");
        KeyPair caKey = rsa();
        ca = cert("CN=Test CA", caKey.getPublic(), "CN=Test CA", caKey.getPrivate(), true, null);
        KeyPair clientKey = rsa();
        client = cert("CN=offboarding", clientKey.getPublic(), "CN=Test CA", caKey.getPrivate(), false, null);
        KeyPair serverKey = rsa();
        server = cert("CN=" + SERVER_HOST, serverKey.getPublic(), "CN=Test CA", caKey.getPrivate(), false, SERVER_HOST);
        write("ca.pem", pem("CERTIFICATE", ca.getEncoded()));
        write("client.pem", pem("CERTIFICATE", client.getEncoded()));
        write("client-key.pem", pem("PRIVATE KEY", clientKey.getPrivate().getEncoded()));
        write("server.pem", pem("CERTIFICATE", server.getEncoded()));
        write("server-key.pem", pem("PRIVATE KEY", serverKey.getPrivate().getEncoded()));
    }

    public static synchronized TestPki get() {
        if (instance == null) {
            try {
                instance = new TestPki();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        return instance;
    }

    public String file(String name) {
        return dir.resolve(name).toString();
    }

    public SSLContext serverContext() {
        return context("server.pem", "server-key.pem");
    }

    public SSLContext clientContext() {
        return context("client.pem", "client-key.pem");
    }

    private SSLContext context(String cert, String key) {
        PemSslStoreDetails keyStore =
                PemSslStoreDetails.forCertificate("file:" + file(cert)).withPrivateKey("file:" + file(key));
        PemSslStoreDetails trust = PemSslStoreDetails.forCertificate("file:" + file("ca.pem"));
        return SslBundle.of(new PemSslStoreBundle(keyStore, trust)).createSslContext();
    }

    private void write(String name, String content) throws Exception {
        Files.writeString(dir.resolve(name), content, StandardCharsets.US_ASCII);
    }

    private static KeyPair rsa() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private static synchronized X509Certificate cert(
            String subject, PublicKey key, String issuer, PrivateKey signer, boolean isCa, String dns)
            throws Exception {
        Instant now = Instant.now();
        X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                new X500Name(issuer),
                BigInteger.valueOf(serial++),
                Date.from(now.minus(1, ChronoUnit.DAYS)),
                Date.from(now.plus(365, ChronoUnit.DAYS)),
                new X500Name(subject),
                key);
        builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(isCa));
        if (isCa) {
            builder.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.keyCertSign | KeyUsage.cRLSign));
        }
        if (dns != null) {
            builder.addExtension(
                    Extension.subjectAlternativeName,
                    false,
                    new GeneralNames(new GeneralName(GeneralName.dNSName, dns)));
        }
        return new JcaX509CertificateConverter()
                .getCertificate(builder.build(new JcaContentSignerBuilder("SHA256withRSA").build(signer)));
    }

    private static String pem(String type, byte[] der) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(der);
        return "-----BEGIN " + type + "-----\n" + body + "\n-----END " + type + "-----\n";
    }
}
