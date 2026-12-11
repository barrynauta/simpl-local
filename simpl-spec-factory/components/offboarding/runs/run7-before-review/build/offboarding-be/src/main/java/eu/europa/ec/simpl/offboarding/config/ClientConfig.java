package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.client.AgentClient;
import eu.europa.ec.simpl.offboarding.client.GaNeighboursClient;
import eu.europa.ec.simpl.offboarding.client.GuardedDnsResolver;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.ServiceTokens;
import eu.europa.ec.simpl.offboarding.client.TimeBox;
import eu.europa.ec.simpl.offboarding.domain.AddressPolicy;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import javax.net.ssl.SSLContext;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.core5.util.Timeout;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.pem.PemSslStoreBundle;
import org.springframework.boot.ssl.pem.PemSslStoreDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/** Outgoing clients: neighbours over HTTP with service tokens, agents over mTLS (E110, AD-25). */
@Configuration(proxyBeanMethods = false)
public class ClientConfig {
    static final List<String> DEFAULT_BLOCKED = List.of(
            "127.0.0.0/8",
            "::1/128",
            "169.254.0.0/16",
            "fe80::/10",
            "10.0.0.0/8",
            "172.16.0.0/12",
            "192.168.0.0/16",
            "fc00::/7",
            "0.0.0.0/8",
            "100.64.0.0/10");

    @Bean
    ServiceTokens serviceTokens(OffboardingProperties p) {
        OffboardingProperties.Tokens t = p.tokens();
        return new ServiceTokens(t.tokenUri(), t.clientId(), t.clientSecret(), t.exchangeAudience());
    }

    @Bean
    TimeBox timeBox(ExecutorService callExecutor, OffboardingProperties p) {
        return new TimeBox(callExecutor, p.callTimeout());
    }

    @Bean(destroyMethod = "close")
    CloseableHttpClient neighbourHttpClient(OffboardingProperties p) {
        return HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setDefaultConnectionConfig(ConnectionConfig.custom()
                                .setConnectTimeout(Timeout.ofSeconds(5))
                                .setSocketTimeout(Timeout.of(p.callTimeout()))
                                .build())
                        .setMaxConnTotal(50)
                        .setMaxConnPerRoute(20)
                        .build())
                .disableAutomaticRetries()
                .disableRedirectHandling()
                .build();
    }

    private static RestClient rest(String baseUrl, CloseableHttpClient http) {
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new HttpComponentsClientHttpRequestFactory(http))
                .build();
    }

    @Bean
    IdentityProviderClient identityProviderClient(
            CloseableHttpClient neighbourHttpClient, ServiceTokens tokens, TimeBox timeBox, OffboardingProperties p) {
        return new IdentityProviderClient(
                rest(p.neighbours().idpBaseUrl(), neighbourHttpClient), tokens, timeBox, 4 * 1024 * 1024);
    }

    @Bean
    GaNeighboursClient gaNeighboursClient(
            CloseableHttpClient neighbourHttpClient, ServiceTokens tokens, TimeBox timeBox, OffboardingProperties p) {
        return new GaNeighboursClient(
                rest(p.neighbours().catalogueBaseUrl(), neighbourHttpClient),
                rest(p.neighbours().onboardingBaseUrl(), neighbourHttpClient),
                rest(p.neighbours().usersrolesBaseUrl(), neighbourHttpClient),
                tokens,
                timeBox,
                p.maxResponseBytes());
    }

    @Bean
    AddressPolicy addressPolicy(OffboardingProperties p) {
        List<String> blocked = new ArrayList<>(DEFAULT_BLOCKED);
        if (p.agents().blockedRanges() != null && !p.agents().blockedRanges().isEmpty()) {
            blocked = new ArrayList<>(p.agents().blockedRanges());
        }
        if (p.agents().ownRanges() != null) {
            blocked.addAll(p.agents().ownRanges());
        }
        return new AddressPolicy(p.agents().allowedSuffixes(), blocked);
    }

    /** mTLS material from PEM files; a missing file stops the start (fail closed). */
    static SSLContext agentSslContext(OffboardingProperties.AgentTls tls) {
        for (String file : List.of(tls.clientCert(), tls.clientKey(), tls.ca())) {
            if (!Files.isReadable(Path.of(file))) {
                throw new IllegalStateException("agent TLS file missing or unreadable: " + file);
            }
        }
        PemSslStoreDetails key =
                PemSslStoreDetails.forCertificate("file:" + tls.clientCert()).withPrivateKey("file:" + tls.clientKey());
        PemSslStoreDetails trust = PemSslStoreDetails.forCertificate("file:" + tls.ca());
        return SslBundle.of(new PemSslStoreBundle(key, trust)).createSslContext();
    }

    @Bean(destroyMethod = "close")
    CloseableHttpClient agentHttpClient(OffboardingProperties p, AddressPolicy policy) {
        return HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setTlsSocketStrategy(new DefaultClientTlsStrategy(agentSslContext(p.agents())))
                        .setDnsResolver(new GuardedDnsResolver(policy))
                        .setDefaultConnectionConfig(ConnectionConfig.custom()
                                .setConnectTimeout(Timeout.ofSeconds(5))
                                .setSocketTimeout(Timeout.of(p.callTimeout()))
                                .build())
                        .setMaxConnTotal(40)
                        .setMaxConnPerRoute(2)
                        .build())
                .setConnectionReuseStrategy((request, response, context) -> false)
                .disableAutomaticRetries()
                .disableRedirectHandling()
                .disableCookieManagement()
                .build();
    }

    @Bean
    CircuitBreakerRegistry agentBreakers(OffboardingProperties p) {
        return CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(p.breakerFailures())
                .minimumNumberOfCalls(p.breakerFailures())
                .failureRateThreshold(100)
                .waitDurationInOpenState(p.breakerOpen())
                .permittedNumberOfCallsInHalfOpenState(1)
                .automaticTransitionFromOpenToHalfOpenEnabled(false)
                .build());
    }

    @Bean
    AgentClient agentClient(
            CloseableHttpClient agentHttpClient,
            AddressPolicy policy,
            CircuitBreakerRegistry agentBreakers,
            OffboardingProperties p) {
        return new AgentClient(
                agentHttpClient,
                policy,
                agentBreakers,
                p.retryWaits(),
                p.callTimeout(),
                p.agents().port(),
                p.agents().path(),
                p.maxResponseBytes());
    }
}
