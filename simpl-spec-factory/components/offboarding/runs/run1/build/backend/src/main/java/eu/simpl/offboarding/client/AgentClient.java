package eu.simpl.offboarding.client;

import eu.simpl.offboarding.config.OffboardingProperties;
import eu.simpl.offboarding.domain.CredentialIdFunction;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.ssl.SSLContexts;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Calls the Contract Manager on a participant agent over Tier 2 mTLS (I10, AD-25): host name under an allowed
 * suffix, resolved once and checked against the blocked and own address ranges, connected to that checked address
 * only, no Authorization header, and the server certificate must be one of the participant's credentials.
 */
@Component
public class AgentClient {
    /** Kind of answer of one try. */
    public enum Kind { OK, TRANSIENT, FAILED, REFUSED_ADDRESS, UNTRUSTED_CERT }

    public record Answer(Kind kind, int agreements, int negotiations) {
        static Answer of(Kind k) {
            return new Answer(k, 0, 0);
        }
    }

    private final OffboardingProperties p;
    private final ObjectMapper json;
    private final AddressPolicy policy;
    private volatile SSLContext ssl;

    public AgentClient(OffboardingProperties p, ObjectMapper json) {
        this.p = p;
        this.json = json;
        this.policy = new AddressPolicy(p.allowedAgentSuffixes(), p.blockedAddressRanges(), p.ownAddressRanges());
    }

    public AddressPolicy policy() {
        return policy;
    }

    /** Address check (no call, no retry when it fails). */
    public InetAddress checkedAddress(String host) {
        if (!policy.hostAllowed(host)) {
            return null;
        }
        try {
            InetAddress[] all = InetAddress.getAllByName(host);
            if (all.length == 0 || Arrays.stream(all).anyMatch(policy::addressBlocked)) {
                return null;
            }
            return all[0];
        } catch (UnknownHostException e) {
            return null;
        }
    }

    /** One try against an already checked address. */
    public Answer call(String host, InetAddress address, Set<String> trustedCredentialIds, long timeoutMillis) {
        DnsResolver pinned = new DnsResolver() {
            @Override
            public InetAddress[] resolve(String h) throws UnknownHostException {
                if (!host.equalsIgnoreCase(h)) {
                    throw new UnknownHostException(h);
                }
                return new InetAddress[] {address};
            }

            @Override
            public String resolveCanonicalHostname(String h) {
                return h;
            }
        };
        Timeout t = Timeout.ofMilliseconds(Math.max(1, timeoutMillis));
        try (CloseableHttpClient client = HttpClients.custom().disableAutomaticRetries().disableRedirectHandling()
                .disableCookieManagement()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create().setDnsResolver(pinned)
                        .setTlsSocketStrategy(new DefaultClientTlsStrategy(sslContext()))
                        .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(t).setSocketTimeout(t)
                                .build()).build())
                .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(t)
                        .setConnectionRequestTimeout(t).build())
                .build()) {
            String url = "https://" + host + (p.agentPort() == 443 ? "" : ":" + p.agentPort()) + p.agentContractPath();
            HttpGet get = new HttpGet(url);
            get.setHeader("Accept", "application/json");
            HttpClientContext ctx = HttpClientContext.create();
            return client.execute(get, ctx, response -> {
                String body = response.getEntity() == null ? null : EntityUtils.toString(response.getEntity());
                if (!trusted(ctx.getSSLSession(), trustedCredentialIds)) {
                    return Answer.of(Kind.UNTRUSTED_CERT);
                }
                int s = response.getCode();
                if (s == 502 || s == 503 || s == 504) {
                    return Answer.of(Kind.TRANSIENT);
                }
                return s == 200 ? parse(body) : Answer.of(Kind.FAILED);
            });
        } catch (SSLException e) {
            return Answer.of(Kind.FAILED);
        } catch (IOException e) {
            return Answer.of(Kind.TRANSIENT);
        }
    }

    static boolean trusted(SSLSession session, Set<String> trustedCredentialIds) {
        try {
            if (session == null) {
                return false;
            }
            Certificate[] chain = session.getPeerCertificates();
            return chain.length > 0 && chain[0] instanceof X509Certificate x
                    && trustedCredentialIds.contains(CredentialIdFunction.of(x));
        } catch (javax.net.ssl.SSLPeerUnverifiedException e) {
            return false;
        }
    }

    Answer parse(String body) {
        try {
            JsonNode n = json.readTree(body == null ? "" : body);
            if (n == null || !n.isObject() || n.size() != 3) {
                return Answer.of(Kind.FAILED);
            }
            JsonNode a = n.get("agreements");
            JsonNode g = n.get("negotiations");
            JsonNode c = n.get("countedAt");
            if (!validCount(a) || !validCount(g) || c == null || !c.isString()) {
                return Answer.of(Kind.FAILED);
            }
            java.time.OffsetDateTime.parse(c.asString());
            return new Answer(Kind.OK, a.asInt(), g.asInt());
        } catch (RuntimeException e) {
            return Answer.of(Kind.FAILED);
        }
    }

    private static boolean validCount(JsonNode n) {
        return n != null && n.isInt() && n.asInt() >= 0;
    }

    private SSLContext sslContext() throws IOException {
        SSLContext s = ssl;
        if (s == null) {
            try {
                KeyStore ks = load(p.agentKeystore(), p.agentKeystorePassword());
                KeyStore ts = load(p.agentTruststore(), p.agentTruststorePassword());
                s = SSLContexts.custom().loadKeyMaterial(ks, p.agentKeystorePassword().toCharArray())
                        .loadTrustMaterial(ts, null).build();
                ssl = s;
            } catch (java.security.GeneralSecurityException e) {
                throw new SSLException("TLS material not usable", e);
            }
        }
        return s;
    }

    private static KeyStore load(String path, String password) throws IOException {
        try (InputStream in = new FileInputStream(path)) {
            KeyStore ks = KeyStore.getInstance("PKCS12");
            ks.load(in, password.toCharArray());
            return ks;
        } catch (java.security.GeneralSecurityException e) {
            throw new IOException("cannot load " + path, e);
        }
    }

    /** Host name and address rules of AD-25. */
    public static final class AddressPolicy {
        private final List<String> suffixes;
        private final List<Cidr> blocked;

        public AddressPolicy(List<String> suffixes, List<String> blocked, List<String> own) {
            this.suffixes = suffixes == null ? List.of()
                    : suffixes.stream().filter(s -> !s.isBlank()).map(s -> s.trim().toLowerCase(Locale.ROOT))
                    .toList();
            this.blocked = java.util.stream.Stream.concat(
                            blocked == null ? java.util.stream.Stream.empty() : blocked.stream(),
                            own == null ? java.util.stream.Stream.empty() : own.stream())
                    .filter(s -> !s.isBlank()).map(Cidr::parse).toList();
        }

        public boolean hostAllowed(String host) {
            if (host == null || host.isBlank() || host.length() > 253) {
                return false;
            }
            String h = host.toLowerCase(Locale.ROOT);
            if (h.equals("localhost") || h.matches("[0-9.]+") || h.contains(":") || h.contains("[")
                    || !h.matches("[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*")) {
                return false;
            }
            return suffixes.stream().anyMatch(s -> h.endsWith(s.startsWith(".") ? s : "." + s));
        }

        public boolean addressBlocked(InetAddress a) {
            return a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress()
                    || a.isMulticastAddress() || blocked.stream().anyMatch(c -> c.contains(a));
        }
    }

    record Cidr(byte[] net, int bits) {
        static Cidr parse(String s) {
            String[] parts = s.trim().split("/");
            try {
                byte[] a = InetAddress.getByName(parts[0]).getAddress();
                return new Cidr(a, parts.length > 1 ? Integer.parseInt(parts[1]) : a.length * 8);
            } catch (UnknownHostException e) {
                throw new IllegalArgumentException("bad address range " + s, e);
            }
        }

        boolean contains(InetAddress addr) {
            byte[] a = addr.getAddress();
            if (a.length != net.length) {
                return false;
            }
            int full = bits / 8;
            for (int i = 0; i < full; i++) {
                if (a[i] != net[i]) {
                    return false;
                }
            }
            int rest = bits % 8;
            if (rest == 0) {
                return true;
            }
            int mask = (0xFF << (8 - rest)) & 0xFF;
            return (a[full] & mask) == (net[full] & mask);
        }
    }

}
