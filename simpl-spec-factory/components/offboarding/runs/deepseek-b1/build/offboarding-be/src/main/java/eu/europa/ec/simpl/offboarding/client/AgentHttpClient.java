package eu.europa.ec.simpl.offboarding.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveContractSummary;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.CredentialIdDerivation;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.net.ssl.KeyManager;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedTrustManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The Contract Manager call on a participant agent over Tier 2 mTLS (AD-25, M16). It checks the
 * host name against the allowed suffixes, refuses forbidden address ranges, verifies the server
 * certificate against the test CA and binds its public key to one of the participant's credential
 * ids (D135). Failures follow the retry and circuit breaker rules of D126 and D147.
 */
@Component
public class AgentHttpClient implements AgentClient {

    private static final Logger log = LoggerFactory.getLogger(AgentHttpClient.class);
    private static final int AGENT_PORT = 443;

    private final OffboardingProperties props;
    private final RequestContext ctx;
    private final ObjectMapper mapper;
    private final AddressChecker addressChecker;
    private final AgentCircuitBreaker breaker;

    private KeyManager[] keyManagers;
    private X509ExtendedTrustManager[] trustManagers;

    public AgentHttpClient(
            OffboardingProperties props,
            RequestContext ctx,
            ObjectMapper mapper,
            AddressChecker addressChecker,
            AgentCircuitBreaker breaker) {
        this.props = props;
        this.ctx = ctx;
        this.mapper = mapper;
        this.addressChecker = addressChecker;
        this.breaker = breaker;
    }

    @jakarta.annotation.PostConstruct
    void init() throws Exception {
        this.keyManagers = loadKeyManagers();
        this.trustManagers = loadTrustManagers();
    }

    @Override
    public ActiveContractSummary getActiveContractSummary(String host, Set<String> expectedCredentialIds) {
        if (!hostAllowed(host)) {
            return null;
        }
        InetAddress address;
        try {
            address = InetAddress.getByName(host);
        } catch (Exception e) {
            log.info("Agent host {} does not resolve; check not possible", host);
            return null;
        }
        if (!addressChecker.isAllowed(address)) {
            log.info("Agent host {} resolves to a forbidden address; check not possible", host);
            return null;
        }
        if (breaker.isOpen(host)) {
            return null;
        }

        CapturingTrustManager capturing = new CapturingTrustManager(trustManagers);
        HttpClient http;
        try {
            http = buildHttpClient(capturing);
        } catch (Exception e) {
            log.info("Agent host {} TLS setup failed; check not possible", host);
            return null;
        }
        URI uri = URI.create("https://" + host + ":" + AGENT_PORT + "/contract/v1/activeContractSummary");
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                .timeout(props.getCallTimeout())
                .header("Accept", "application/json")
                .GET();
        String correlationId = ctx.correlationId();
        if (correlationId != null) {
            requestBuilder.header("X-Correlation-Id", correlationId);
        }
        String traceparent = ctx.traceparent();
        if (traceparent != null) {
            requestBuilder.header("traceparent", traceparent);
        }

        List<Duration> waits = props.getRetryWaits();
        int attempt = 0;
        while (true) {
            try {
                HttpResponse<String> response = http.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status == 200) {
                    breaker.success(host);
                    X509Certificate peer = capturing.leaf();
                    if (peer == null || !expectedCredentialIds.contains(CredentialIdDerivation.derive(peer))) {
                        log.info("Agent host {} certificate does not bind to a participant credential", host);
                        return null;
                    }
                    return mapper.readValue(response.body(), ActiveContractSummary.class);
                }
                if (status == 502 || status == 503 || status == 504) {
                    if (attempt < waits.size()) {
                        sleep(waits.get(attempt));
                        attempt++;
                        continue;
                    }
                    breaker.failure(host);
                    return null;
                }
                if (status >= 500) {
                    breaker.failure(host);
                    return null;
                }
                // 4xx: not a breaker failure (D126).
                return null;
            } catch (Exception e) {
                if (attempt < waits.size() && retryable(e)) {
                    sleep(waits.get(attempt));
                    attempt++;
                    continue;
                }
                breaker.failure(host);
                return null;
            }
        }
    }

    private static boolean retryable(Exception e) {
        return e instanceof java.io.IOException
                || e instanceof java.net.http.HttpTimeoutException
                || e instanceof java.net.http.HttpConnectTimeoutException;
    }

    private boolean hostAllowed(String host) {
        List<String> suffixes = props.getAllowedAgentSuffixes();
        if (suffixes == null || suffixes.isEmpty()) {
            return false;
        }
        String lower = host.toLowerCase();
        for (String suffix : suffixes) {
            if (lower.endsWith(suffix.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private HttpClient buildHttpClient(CapturingTrustManager capturing) throws Exception {
        SSLContext ssl = SSLContext.getInstance("TLS");
        ssl.init(keyManagers, new TrustManager[] {capturing}, new SecureRandom());
        return HttpClient.newBuilder()
                .sslContext(ssl)
                .connectTimeout(props.getCallTimeout())
                .build();
    }

    private KeyManager[] loadKeyManagers() throws Exception {
        String path = props.getClientKeystore();
        if (path == null || path.isBlank()) {
            throw new IllegalStateException("The mTLS client keystore is not configured");
        }
        KeyStore ks = KeyStore.getInstance(props.getClientKeystoreType());
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            ks.load(in, password(props.getClientKeystorePassword()));
        }
        KeyManagerFactory kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        kmf.init(ks, password(props.getClientKeystorePassword()));
        return kmf.getKeyManagers();
    }

    private X509ExtendedTrustManager[] loadTrustManagers() throws Exception {
        String path = props.getTruststore();
        if (path == null || path.isBlank()) {
            throw new IllegalStateException("The mTLS truststore (CA file) is not configured");
        }
        KeyStore ts = KeyStore.getInstance(props.getTruststoreType());
        try (InputStream in = Files.newInputStream(Path.of(path))) {
            ts.load(in, password(props.getTruststorePassword()));
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(ts);
        TrustManager[] managers = tmf.getTrustManagers();
        X509ExtendedTrustManager[] extended = new X509ExtendedTrustManager[managers.length];
        for (int i = 0; i < managers.length; i++) {
            extended[i] = (X509ExtendedTrustManager) managers[i];
        }
        return extended;
    }

    private static char[] password(String value) {
        return value == null ? new char[0] : value.toCharArray();
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration.toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** A trust manager that delegates to the truststore and captures the peer's leaf certificate. */
    private static final class CapturingTrustManager extends X509ExtendedTrustManager {

        private final X509ExtendedTrustManager[] delegates;
        private volatile X509Certificate leaf;

        CapturingTrustManager(X509ExtendedTrustManager[] delegates) {
            this.delegates = delegates;
        }

        X509Certificate leaf() {
            return leaf;
        }

        private void check(X509Certificate[] chain) {
            leaf = chain == null || chain.length == 0 ? null : chain[0];
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkClientTrusted(chain, authType, engine);
            }
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkServerTrusted(chain, authType, engine);
            }
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkClientTrusted(chain, authType, socket);
            }
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkServerTrusted(chain, authType, socket);
            }
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkClientTrusted(chain, authType);
            }
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType)
                throws java.security.cert.CertificateException {
            check(chain);
            for (X509ExtendedTrustManager d : delegates) {
                d.checkServerTrusted(chain, authType);
            }
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return delegates.length == 0 ? new X509Certificate[0] : delegates[0].getAcceptedIssuers();
        }
    }
}
