package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.domain.AddressPolicy;
import eu.simpl.offboarding.domain.AgentAnswer;
import eu.simpl.offboarding.domain.CredentialIdFunction;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLException;
import javax.net.ssl.SSLSession;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.client5.http.ssl.ClientTlsStrategyBuilder;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.ssl.SSLContexts;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

/**
 * The contract check call to a participant agent (I10, AD-25): host and address checks, mTLS with the
 * governance authority's credential, server certificate bound to one of P's credentials, timeouts, retries
 * and a per-agent circuit breaker keyed by tier2Fqdn (A34, D126, D147). No Authorization header.
 */
@Component
public class AgentClient {
  private static final Logger LOG = LoggerFactory.getLogger(AgentClient.class);
  private static final Set<Integer> RETRY = NeighbourHttp.CHECK_RETRY;

  /** Thrown by the resolver when the address check fails; never retried. */
  static class BlockedAddress extends UnknownHostException {
    BlockedAddress(String host) {
      super("blocked address for " + host);
    }
  }

  private enum Kind { OK, RETRY, FAIL, NOT_COUNTED }

  private record Try(Kind kind, AgentAnswer answer) {}

  private final Settings settings;
  private final AddressPolicy policy;
  private final CircuitBreakerRegistry breakers;
  private final CloseableHttpClient client;

  public AgentClient(Settings settings) {
    this.settings = settings;
    this.policy = new AddressPolicy(settings.allowedAgentSuffixes, settings.blockedRanges, settings.ownRanges);
    this.breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
        .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
        .slidingWindowSize(settings.breakerFailures).minimumNumberOfCalls(settings.breakerFailures)
        .failureRateThreshold(100f).waitDurationInOpenState(settings.breakerOpen)
        .permittedNumberOfCallsInHalfOpenState(1).automaticTransitionFromOpenToHalfOpenEnabled(false).build());
    this.client = buildClient(settings, policy);
  }

  /** Asks one agent; any answer other than 200 with a valid body from the bound certificate is not possible. */
  public AgentAnswer activeContracts(String host, Set<String> validCredentialIds, Ctx ctx, Instant deadline) {
    if (!policy.hostAllowed(host)) {
      return AgentAnswer.notPossible();
    }
    CircuitBreaker breaker = breakers.circuitBreaker(host);
    if (!breaker.tryAcquirePermission()) {
      return AgentAnswer.notPossible();
    }
    long start = System.nanoTime();
    Try last = null;
    for (int i = 0; i <= settings.retryWaits.size(); i++) {
      if (i > 0 && !NeighbourHttp.sleep(settings.retryWaits.get(i - 1), deadline)) {
        break;
      }
      Duration left = Duration.between(Instant.now(), deadline);
      if (left.toMillis() < 50) {
        break;
      }
      last = once(host, validCredentialIds, ctx, left.compareTo(settings.callTimeout) < 0 ? left : settings.callTimeout);
      if (last.kind != Kind.RETRY) {
        break;
      }
    }
    long took = System.nanoTime() - start;
    if (last == null || last.kind == Kind.RETRY || last.kind == Kind.FAIL) {
      breaker.onError(took, TimeUnit.NANOSECONDS, new IOException("agent call failed"));
      return AgentAnswer.notPossible();
    }
    breaker.onSuccess(took, TimeUnit.NANOSECONDS);
    return last.answer;
  }

  private Try once(String host, Set<String> validCredentialIds, Ctx ctx, Duration timeout) {
    String url = "https://" + host + (settings.agentPort == 443 ? "" : ":" + settings.agentPort)
        + "/contract/v1/activeContractSummary";
    HttpGet get = new HttpGet(url);
    get.setConfig(RequestConfig.custom().setResponseTimeout(Timeout.of(timeout))
        .setConnectionRequestTimeout(Timeout.of(timeout)).build());
    get.setHeader("Accept", "application/json");
    get.setHeader("X-Correlation-Id", ctx.correlationId());
    if (ctx.traceparent() != null) {
      get.setHeader("traceparent", ctx.traceparent());
    }
    HttpClientContext hc = HttpClientContext.create();
    try {
      return client.execute(get, hc, response -> {
        int status = response.getCode();
        String body = response.getEntity() == null ? "" : EntityUtils.toString(response.getEntity(), 65536);
        return evaluate(status, body, hc.getSSLSession(), validCredentialIds);
      });
    } catch (BlockedAddress e) {
      LOG.info("agent {} not called: address check failed", host);
      return new Try(Kind.NOT_COUNTED, AgentAnswer.notPossible());
    } catch (SSLException e) {
      return new Try(Kind.FAIL, AgentAnswer.notPossible());
    } catch (SocketTimeoutException | UnknownHostException e) {
      return new Try(Kind.RETRY, AgentAnswer.notPossible());
    } catch (IOException | RuntimeException e) {
      return new Try(Kind.RETRY, AgentAnswer.notPossible());
    }
  }

  private Try evaluate(int status, String body, SSLSession session, Set<String> validCredentialIds) {
    if (RETRY.contains(status)) {
      return new Try(Kind.RETRY, AgentAnswer.notPossible());
    }
    if (status >= 500) {
      return new Try(Kind.FAIL, AgentAnswer.notPossible());
    }
    if (status != 200) {
      return new Try(Kind.NOT_COUNTED, AgentAnswer.notPossible());
    }
    if (!boundToParticipant(session, validCredentialIds)) {
      LOG.info("agent answer not used: server certificate is not a credential of the participant");
      return new Try(Kind.NOT_COUNTED, AgentAnswer.notPossible());
    }
    JsonNode n = Json.tryParse(body);
    if (!validSummary(n)) {
      return new Try(Kind.NOT_COUNTED, AgentAnswer.notPossible());
    }
    return new Try(Kind.OK, AgentAnswer.count(n.get("agreements").asInt(), n.get("negotiations").asInt()));
  }

  static boolean boundToParticipant(SSLSession session, Set<String> validCredentialIds) {
    try {
      if (session == null) {
        return false;
      }
      Certificate[] chain = session.getPeerCertificates();
      if (chain.length == 0 || !(chain[0] instanceof X509Certificate leaf)) {
        return false;
      }
      return validCredentialIds.contains(CredentialIdFunction.of(leaf));
    } catch (javax.net.ssl.SSLPeerUnverifiedException e) {
      return false;
    }
  }

  static boolean validSummary(JsonNode n) {
    if (n == null || !n.isObject() || n.size() != 3) {
      return false;
    }
    return count(n.get("agreements")) && count(n.get("negotiations"))
        && GovernanceNeighbours.dateTime(Json.text(n, "countedAt"));
  }

  private static boolean count(JsonNode v) {
    return v != null && v.isIntegralNumber() && v.canConvertToInt() && v.asInt() >= 0;
  }

  private static CloseableHttpClient buildClient(Settings s, AddressPolicy policy) {
    DnsResolver resolver = new DnsResolver() {
      @Override
      public InetAddress[] resolve(String host) throws UnknownHostException {
        InetAddress[] all = InetAddress.getAllByName(host);
        for (InetAddress a : all) {
          if (!policy.addressAllowed(a)) {
            throw new BlockedAddress(host);
          }
        }
        return new InetAddress[] {all[0]};
      }

      @Override
      public String resolveCanonicalHostname(String host) {
        return host;
      }
    };
    return HttpClients.custom()
        .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
            .setTlsSocketStrategy(ClientTlsStrategyBuilder.create().setSslContext(sslContext(s)).buildClassic())
            .setDnsResolver(resolver)
            .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(Timeout.of(s.callTimeout))
                .setSocketTimeout(Timeout.of(s.callTimeout)).build())
            .setMaxConnTotal(100).setMaxConnPerRoute(5).build())
        .setConnectionReuseStrategy((request, response, context) -> false)
        .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement().build();
  }

  static SSLContext sslContext(Settings s) {
    try {
      CertificateFactory cf = CertificateFactory.getInstance("X.509");
      KeyStore trust = KeyStore.getInstance("PKCS12");
      trust.load(null, null);
      try (InputStream in = Files.newInputStream(Path.of(s.agentCaFile))) {
        trust.setCertificateEntry("ca", cf.generateCertificate(in));
      }
      KeyStore keys = KeyStore.getInstance("PKCS12");
      keys.load(null, null);
      Certificate[] chain;
      try (InputStream in = Files.newInputStream(Path.of(s.clientCertFile))) {
        chain = cf.generateCertificates(in).toArray(new Certificate[0]);
      }
      keys.setKeyEntry("client", privateKey(Path.of(s.clientKeyFile)), new char[0], chain);
      return SSLContexts.custom().loadTrustMaterial(trust, null).loadKeyMaterial(keys, new char[0]).build();
    } catch (Exception e) {
      LOG.warn("agent TLS material not loaded ({}); agent checks will be NOT_POSSIBLE", e.getMessage());
      try {
        return SSLContexts.custom().build();
      } catch (Exception inner) {
        throw new IllegalStateException(inner);
      }
    }
  }

  static PrivateKey privateKey(Path file) throws Exception {
    String pem = Files.readString(file, StandardCharsets.US_ASCII);
    String b64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
    PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(b64));
    try {
      return KeyFactory.getInstance("EC").generatePrivate(spec);
    } catch (java.security.spec.InvalidKeySpecException e) {
      return KeyFactory.getInstance("RSA").generatePrivate(spec);
    }
  }
}
